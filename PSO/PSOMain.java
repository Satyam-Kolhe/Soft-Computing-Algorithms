import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

class Particle {
    public double x, y;
    public double vx, vy;
    public double pbestX, pbestY;
    public double pbestValue;
    public List<double[]> history;

    public Particle(double x, double y, double vx, double vy, double pbestValue) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.pbestX = x;
        this.pbestY = y;
        this.pbestValue = pbestValue;
        this.history = new ArrayList<>();
        this.history.add(new double[] { x, y });
    }

    public void updatePBest(double newFitness) {
        if (newFitness < this.pbestValue) {
            this.pbestX = this.x;
            this.pbestY = this.y;
            this.pbestValue = newFitness;
        }
    }
    public void saveHistory() {
        this.history.add(new double[] { this.x, this.y });
    }
}

public class PSOMain {

    private static final int NUM_PARTICLES = 8;
    private static final int NUM_ITERATIONS = 506;
    private static final double W = 0.5; // Inertia weight
    private static double C1; // Cognitive component weight
    private static double C2; // Social component weight
    private static final String LOG_FILE = "pso_particle_log_rosenbrock.txt";

    // Global best position and value
    private static double gbestX;
    private static double gbestY;
    private static double gbestValue = Double.MAX_VALUE;

    private static final Random random = new Random();

    // Rosenbrock function
    // * f(x, y) = (1 - x)^2 + 100 * (y - x^2)^2

    private static double fitness(double x, double y) {
        double term1 = (1.0 - x);
        double term2 = (y - x * x);
        return term1 * term1 + 100.0 * term2 * term2;
    }

    private static List<Particle> initializeSwarm(Scanner scanner) {
        List<Particle> particles = new ArrayList<>();
        System.out.println("\nEnter initial positions for " + NUM_PARTICLES + " particles (within range -5 to 5).");
        System.out.println("Enter 'x y' (e.g., '1.0 2.0') or just press Enter to randomize.\n");

        for (int i = 0; i < NUM_PARTICLES; i++) {
            double x, y;
            double vx = random.nextDouble() * 2.0 - 1.0; // Random velocity between -1 and 1
            double vy = random.nextDouble() * 2.0 - 1.0;

            try {
                System.out.print("Particle " + (i + 1) + " position (x y): ");
                String line = scanner.nextLine().trim();

                if (line.isEmpty()) {
                    // Randomize
                    x = random.nextDouble() * 10.0 - 5.0; // Random position between -5 and 5
                    y = random.nextDouble() * 10.0 - 5.0;
                    System.out.printf("(Randomized: %.3f, %.3f)\n", x, y);
                } else {
                    // Parse input
                    String[] parts = line.split("\\s+");
                    x = Double.parseDouble(parts[0]);
                    y = Double.parseDouble(parts[1]);
                }
            } catch (Exception e) {
                // Fallback to randomization if input is invalid
                x = random.nextDouble() * 10.0 - 5.0;
                y = random.nextDouble() * 10.0 - 5.0;
                System.out.printf("Invalid input. Randomized: (%.3f, %.3f)\n", x, y);
            }

            double initialFitness = fitness(x, y);
            Particle p = new Particle(x, y, vx, vy, initialFitness);
            particles.add(p);

            // Update global best with initial particle position
            if (initialFitness < gbestValue) {
                gbestValue = initialFitness;
                gbestX = x;
                gbestY = y;
            }
        }
        return particles;
    }

    private static void runPSO(List<Particle> particles) {
        try (FileWriter file = new FileWriter(LOG_FILE)) {
            // Write log header
            file.write("Iteration,Particle,Pos_X,Pos_Y,PBest_X,PBest_Y,GBest_X,GBest_Y,Fitness\n");

            for (int t = 0; t < NUM_ITERATIONS; t++) {
                for (int idx = 0; idx < particles.size(); idx++) {
                    Particle p = particles.get(idx);

                    // Generate random numbers r1 and r2
                    double r1 = random.nextDouble();
                    double r2 = random.nextDouble();

                    // Update velocity components (v_new = w*v_old + c1*r1*(pbest - x) +
                    // c2*r2*(gbest - x))
                    p.vx = W * p.vx
                            + C1 * r1 * (p.pbestX - p.x)
                            + C2 * r2 * (gbestX - p.x);

                    p.vy = W * p.vy
                            + C1 * r1 * (p.pbestY - p.y)
                            + C2 * r2 * (gbestY - p.y);

                    // Update position
                    p.x += p.vx;
                    p.y += p.vy;

                    // Calculate new fitness
                    double f_val = fitness(p.x, p.y);

                    // Update personal best (pbest)
                    p.updatePBest(f_val);

                    // Update global best (gbest)
                    if (f_val < gbestValue) {
                        gbestValue = f_val;
                        gbestX = p.x;
                        gbestY = p.y;
                    }
                    p.saveHistory();
                    file.write(String.format("%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f\n",
                            t + 1, idx + 1, p.x, p.y, p.pbestX, p.pbestY, gbestX, gbestY, f_val));
                }
            }

            System.out.printf("\nPSO finished after %d iterations.\n", NUM_ITERATIONS);
            System.out.printf("Final Global Best Position: (%.4f, %.4f), Fitness: %.6f\n", gbestX, gbestY, gbestValue);
            System.out.printf("Log file written to: %s\n", LOG_FILE);

        } catch (IOException e) {
            System.err.println("An error occurred while writing to the log file: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        C1 = random.nextDouble() * (2.5 - 1.5) + 1.5;
        C2 = 4.0 - C1;
        System.out.printf("Using c1 = %.3f, c2 = %.3f\n", C1, C2);

        Scanner scanner = new Scanner(System.in);
        List<Particle> particles = initializeSwarm(scanner);
        scanner.close();

        runPSO(particles);
    }
}
