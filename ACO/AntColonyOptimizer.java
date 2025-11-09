import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.io.FileOutputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

/**
 * AntColonyOptimizer contains the core logic for the Ant Colony Optimization (ACO) algorithm.
 * This version is a runnable command-line program that executes the full simulation
 * and saves the results to a file for the Visualizer to read.
 */
public class AntColonyOptimizer {

    // --- Core Simulation Parameters ---
    private final double[][] cost;
    private final int N;
    private final double ALPHA; // Influence of pheromone
    private final double BETA;  // Influence of heuristic information (1/cost)
    private final double Q;     // Pheromone deposit factor
    private final double RHO;   // Pheromone evaporation rate
    public final Random rand;

    private final List<int[]> givenAnts = Arrays.asList(
        new int[]{0,1,2,1,0},
        new int[]{0,2,0},
        new int[]{0,3,2,3,0}
    );

    private double[][] pher; // The pheromone matrix state

    /**
     * Represents the result of a single ant's tour.
     * Must implement Serializable to be saved to a file.
     */
    public static class AntTourResult implements Serializable {
        private static final long serialVersionUID = 1L; // For serialization
        public final int antNumber;
        public final int[] tour;
        public final double length;
        public final List<double[]> stepProbabilities;
        public final List<Integer> selectedNodes;

        public AntTourResult(int antNumber, int[] tour, double length, List<double[]> stepProbs, List<Integer> selectedNodes) {
            this.antNumber = antNumber;
            this.tour = tour;
            this.length = length;
            this.stepProbabilities = stepProbs;
            this.selectedNodes = selectedNodes;
        }
    }

    /**
     * A container class to hold ALL simulation results for serialization.
     * This is the object that gets saved to the file.
     */
    public static class SimulationResult implements Serializable {
        private static final long serialVersionUID = 2L; // For serialization
        public List<int[]> givenAntPaths;
        public double[][] pheromoneAfterGivenAnts;
        public double[][] pheromoneBeforeEvaporation;
        public double[][] pheromoneAfterEvaporation;
        public double[][] transitionProbabilities;
        public AntTourResult ant4Result;
        public AntTourResult ant5Result;
        public double[][] finalPheromoneMatrix;
    }

    // --- Main Program Entry Point ---
    public static void main(String[] args) {
        System.out.println("Starting Ant Colony Optimizer...");

        // 1. Define Constants
        double[][] COST = {
            {0, 5, 15, 4},
            {5, 0, 4, 8},
            {15, 4, 0, 1},
            {4, 8, 1, 0}
        };
        double ALPHA = 1.0;
        double BETA  = 2.0;
        double Q     = 1.0;
        double RHO   = 0.20;
        long RANDOM_SEED = 12345;
        String OUTPUT_FILE = "aco_results.dat";

        // 2. Initialize Optimizer and Results Object
        AntColonyOptimizer optimizer = new AntColonyOptimizer(COST, ALPHA, BETA, Q, RHO, RANDOM_SEED);
        SimulationResult result = new SimulationResult();

        // 3. Run Simulation Steps
        System.out.println("\n--- Phase 1: Running 3 Given Ants ---");
        result.givenAntPaths = optimizer.runInitialDeposition();
        for (int i = 0; i < result.givenAntPaths.size(); i++) {
            System.out.println("Path " + (i+1) + ": " + pathToString(result.givenAntPaths.get(i)));
        }
        result.pheromoneAfterGivenAnts = optimizer.getPheromoneMatrix();
        System.out.println("\nPheromone Matrix after 3 ants (before evaporation):");
        printMatrixToConsole(result.pheromoneAfterGivenAnts);

        System.out.println("\n--- Phase 2: Applying Evaporation ---");
        result.pheromoneBeforeEvaporation = optimizer.getPheromoneMatrix(); // Snapshot before
        optimizer.applyEvaporation();
        result.pheromoneAfterEvaporation = optimizer.getPheromoneMatrix(); // Snapshot after
        System.out.println("Pheromone Matrix after evaporation (RHO=" + RHO + "):");
        printMatrixToConsole(result.pheromoneAfterEvaporation);

        System.out.println("\n--- Phase 3: Calculating Transition Probabilities ---");
        result.transitionProbabilities = optimizer.computeTransitionProbabilities();
        printMatrixToConsole(result.transitionProbabilities);

        System.out.println("\n--- Phase 4: Running Ant 4 ---");
        result.ant4Result = optimizer.runSingleAntTour(4, 0);
        System.out.println("Ant 4 Tour: " + pathToString(result.ant4Result.tour));
        System.out.println("Ant 4 Length: " + result.ant4Result.length);

        System.out.println("\n--- Phase 5: Running Ant 5 ---");
        result.ant5Result = optimizer.runSingleAntTour(5, 0);
        System.out.println("Ant 5 Tour: " + pathToString(result.ant5Result.tour));
        System.out.println("Ant 5 Length: " + result.ant5Result.length);

        result.finalPheromoneMatrix = optimizer.getPheromoneMatrix();
        System.out.println("\nFinal Pheromone Matrix:");
        printMatrixToConsole(result.finalPheromoneMatrix);

        // 4. Save Results to File
        try (FileOutputStream fos = new FileOutputStream(OUTPUT_FILE);
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(result);
            System.out.println("\nSUCCESS: Simulation results saved to " + OUTPUT_FILE);
        } catch (Exception e) {
            System.err.println("Error saving simulation results: " + e.getMessage());
            e.printStackTrace();
        }
    }


    // --- Optimizer Constructor and Methods ---

    public AntColonyOptimizer(double[][] costMatrix, double alpha, double beta, double q, double rho, long seed) {
        this.cost = costMatrix;
        this.N = costMatrix.length;
        this.ALPHA = alpha;
        this.BETA = beta;
        this.Q = q;
        this.RHO = rho;
        this.rand = new Random(seed);
        this.pher = new double[N][N];
        for (int i=0; i<N; i++) for (int j=0; j<N; j++) if (i != j) pher[i][j] = 0.001;
    }

    public List<int[]> runInitialDeposition() {
        for (int[] path : givenAnts) {
            double length = pathLength(path);
            addPheromoneFromPath(path, length);
        }
        return givenAnts;
    }

    public void applyEvaporation() {
        for (int i=0; i<N; i++) for (int j=0; j<N; j++) pher[i][j] *= (1.0 - RHO);
    }

    public double[][] computeTransitionProbabilities() {
        double[][] prob = new double[N][N];
        for (int i=0; i<N; i++) {
            double sum = 0.0;
            double[] w = new double[N];
            for (int j=0; j<N; j++) {
                if (i == j) continue;
                double tau = Math.pow(pher[i][j], ALPHA);
                double eta = (cost[i][j] > 0) ? Math.pow(1.0 / cost[i][j], BETA) : 0.0;
                w[j] = tau * eta;
                sum += w[j];
            }
            if (sum <= 0.0) {
                for (int j=0; j<N; j++) if (i != j) prob[i][j] = 1.0 / (N - 1);
            } else {
                for (int j=0; j<N; j++) prob[i][j] = w[j] / sum;
            }
        }
        return prob;
    }

    public AntTourResult runSingleAntTour(int antNum, int start) {
        boolean[] visited = new boolean[N];
        int[] tour = new int[N + 1];
        int cur = start;
        tour[0] = cur;
        visited[cur] = true;

        List<double[]> stepProbs = new ArrayList<>();
        List<Integer> selectedNodes = new ArrayList<>();

        for (int step = 1; step < N; step++) {
            double[] probs = calculateProbabilities(cur, visited);
            stepProbs.add(probs);
            
            int next = rouletteSelect(probs);
            if (next == -1) { // Fallback
                for (int j = 0; j < N; j++) if (!visited[j]) { next = j; break; }
            }

            selectedNodes.add(next);
            tour[step] = next;
            visited[next] = true;
            cur = next;
        }

        tour[N] = start;
        double tourLength = tourLength(tour);
        addPheromoneFromTour(tour, tourLength); // Update internal pheromone matrix
        return new AntTourResult(antNum, tour, tourLength, stepProbs, selectedNodes);
    }

    public double[] calculateProbabilities(int cur, boolean[] visited) {
        double sum = 0.0;
        double[] weights = new double[N];
        for (int j = 0; j < N; j++) {
            if (!visited[j]) {
                double tau = Math.pow(pher[cur][j], ALPHA);
                double eta = (cost[cur][j] > 0) ? Math.pow(1.0 / cost[cur][j], BETA) : 0.0;
                weights[j] = tau * eta;
                sum += weights[j];
            } else {
                weights[j] = 0.0;
            }
        }

        double[] probs = new double[N];
        if (sum <= 0.0) {
            int cnt = 0; for (int j = 0; j < N; j++) if (!visited[j]) cnt++;
            for (int j = 0; j < N; j++) if (!visited[j]) probs[j] = 1.0 / cnt;
        } else {
            for (int j = 0; j < N; j++) if (!visited[j]) probs[j] = weights[j] / sum;
        }
        return probs;
    }

    public double[][] getPheromoneMatrix() {
        return copyMatrix(pher);
    }
    
    public int rouletteSelect(double[] probs) {
        double sum = 0.0; for (double p: probs) sum += p;
        if (sum <= 0.0) return -1;
        double r = rand.nextDouble() * sum;
        double acc = 0.0;
        for (int i=0; i<probs.length; i++) {
            acc += probs[i];
            if (acc >= r) return i;
        }
        return -1;
    }

    private double pathLength(int[] p) {
        double s = 0;
        for (int i = 0; i < p.length - 1; i++) s += cost[p[i]][p[i+1]];
        return s;
    }
    
    public double tourLength(int[] tour) {
        return pathLength(tour);
    }

    private void addPheromoneFromPath(int[] path, double length) {
        if (length <= 0) return;
        double dep = Q / length;
        for (int i = 0; i < path.length - 1; i++) {
            int a = path[i], b = path[i+1];
            pher[a][b] += dep;
            pher[b][a] += dep;
        }
    }

    private void addPheromoneFromTour(int[] tour, double length) {
        addPheromoneFromPath(tour, length);
    }

    private double[][] copyMatrix(double[][] m) {
        double[][] r = new double[m.length][m[0].length];
        for (int i=0; i<m.length; i++) r[i] = Arrays.copyOf(m[i], m[i].length);
        return r;
    }

    public static String pathToString(int[] p) {
        StringBuilder sb = new StringBuilder();
        for (int i=0; i<p.length; i++) {
            sb.append(p[i]);
            if (i < p.length-1) sb.append("->");
        }
        return sb.toString();
    }

    public static void printMatrixToConsole(double[][] p) {
        for (int i=0; i<p.length; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j=0; j<p[i].length; j++) {
                sb.append(String.format("%10.6f", p[i][j]));
            }
            System.out.println(sb.toString());
        }
    }
}