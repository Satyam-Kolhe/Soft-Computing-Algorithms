import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

class Wolf {
    public double[] position; //x,y
    public double fitness;
    public List<double[]> history;

    public Wolf(double x, double y) {
        this.position = new double[]{x, y};
        this.fitness = Double.MAX_VALUE;
        this.history = new ArrayList<>();
        this.history.add(new double[]{x, y});
    }

   
    public void saveHistory() {
        this.history.add(Arrays.copyOf(this.position, 2));
    }
}

public class GWO {

    private static final int NUM_WOLVES = 8;
    private static final int DIMENSIONS = 2;
    private static final int NUM_ITERATIONS = 506;
    private static final double MIN_BOUND = -5.0;
    private static final double MAX_BOUND = 5.0;
    private static final String LOG_FILE = "gwo_wolf_log_rosenbrock.txt";
	private static final double TOLERANCE = 1e-8;
    private static final double ROSENBROCK_A = 1.0; // target x
    private static final double ROSENBROCK_B = 100.0; // curvature
    
    // The top three best solutions (Alpha, Beta, Delta)
    private static Wolf alphaWolf;
    private static Wolf betaWolf;
    private static Wolf deltaWolf;

    private static final Random random = new Random();

    //  * The Rosenbrock function (to be minimized).
    //  * f(x, y) = (1 - x)^2 + 100 * (y - x^2)^2

    private static double fitness(double x, double y) {
        double dx = ROSENBROCK_A - x;
        double dy = y - x * x;
        return dx * dx + ROSENBROCK_B * dy * dy;
    }
    
    
    // Calculates the fitness for a wolf's position array.
     
    private static double calculateFitness(Wolf wolf) {
        return fitness(wolf.position[0], wolf.position[1]);
    }
    private static Wolf[] initializeSwarm(Scanner scanner) {
        Wolf[] wolves = new Wolf[NUM_WOLVES];
        
        System.out.println("\n--- Grey Wolf Optimization (GWO) Initializer ---");
        System.out.println("Objective: Minimize Rosenbrock Function on [-5, 5] range.");
        System.out.println("Enter initial positions for " + NUM_WOLVES + " wolves (within range -5 to 5).");
        System.out.println("Enter 'x y' (e.g., '1.0 2.0') or just press Enter to randomize.\n");

        for (int i = 0; i < NUM_WOLVES; i++) {
            double x, y;

            try {
                System.out.print("Wolf " + (i + 1) + " position (x y): ");
                String line = scanner.nextLine().trim();

                if (line.isEmpty()) {
                    // Randomize
                    x = random.nextDouble() * (MAX_BOUND - MIN_BOUND) + MIN_BOUND;
                    y = random.nextDouble() * (MAX_BOUND - MIN_BOUND) + MIN_BOUND;
                    System.out.printf("(Randomized: %.3f, %.3f)\n", x, y);
                } else {
                    // Parse input
                    String[] parts = line.split("\\s+");
                    x = Double.parseDouble(parts[0]);
                    y = Double.parseDouble(parts[1]);
                }
            } catch (Exception e) {
                // Fallback to randomization if input is invalid
                x = random.nextDouble() * (MAX_BOUND - MIN_BOUND) + MIN_BOUND;
                y = random.nextDouble() * (MAX_BOUND - MIN_BOUND) + MIN_BOUND;
                System.out.printf("Invalid input. Randomized: (%.3f, %.3f)\n", x, y);
            }

            wolves[i] = new Wolf(x, y);
            wolves[i].fitness = calculateFitness(wolves[i]);
        }
        
        // Initial sorting to find Alpha, Beta, Delta
        Arrays.sort(wolves, Comparator.comparingDouble(w -> w.fitness));
        alphaWolf = wolves[0];
        betaWolf = wolves[1];
        deltaWolf = wolves[2];
        
        System.out.printf("\nInitial Alpha Fitness: %.6f at (%.4f, %.4f)\n", 
            alphaWolf.fitness, alphaWolf.position[0], alphaWolf.position[1]);
            
        return wolves;
    }
    private static double clamp(double pos) {
        return Math.max(MIN_BOUND, Math.min(MAX_BOUND, pos));
    }
	private static void runGWO(Wolf[] wolves) {
        try (FileWriter file = new FileWriter(LOG_FILE)) {
			file.write("Iteration,Wolf,Pos_X,Pos_Y,Alpha_X,Alpha_Y,Beta_X,Beta_Y,Delta_X,Delta_Y,Fitness,GlobalBest_X,GlobalBest_Y,GlobalBest_Fitness\n");

			for (int t = 0; t < NUM_ITERATIONS; t++) {
                
                // 1. Calculate 'a' parameter (a decreases linearly from 2 to 0)
                double a = 2.0 - t * (2.0 / NUM_ITERATIONS);
				
				// 2. Update all wolves' positions for this iteration
				for (int idx = 0; idx < wolves.length; idx++) {
                    Wolf currentWolf = wolves[idx];
                    
                    // Arrays to store the predicted position components (X1, X2, X3)
                    double[] predictedPos = new double[DIMENSIONS];

                    // Loop through dimensions (X and Y)
                    for (int d = 0; d < DIMENSIONS; d++) {
                        
                        // Calculate A and C vectors for each of the three leaders (Alpha, Beta, Delta)
                        // A = 2*a*r1 - a
                        // C = 2*r2
                        
                        // --- Alpha Wolf influence ---
                        double r1_alpha = random.nextDouble();
                        double A1 = 2 * a * r1_alpha - a;
                        double r2_alpha = random.nextDouble();
                        double C1 = 2 * r2_alpha;
                        double D_alpha = Math.abs(C1 * alphaWolf.position[d] - currentWolf.position[d]);
                        double X1 = alphaWolf.position[d] - A1 * D_alpha;
                        
                        // --- Beta Wolf influence ---
                        double r1_beta = random.nextDouble();
                        double A2 = 2 * a * r1_beta - a;
                        double r2_beta = random.nextDouble();
                        double C2 = 2 * r2_beta;
                        double D_beta = Math.abs(C2 * betaWolf.position[d] - currentWolf.position[d]);
                        double X2 = betaWolf.position[d] - A2 * D_beta;
                        
                        // --- Delta Wolf influence ---
                        double r1_delta = random.nextDouble();
                        double A3 = 2 * a * r1_delta - a;
                        double r2_delta = random.nextDouble();
                        double C3 = 2 * r2_delta;
                        double D_delta = Math.abs(C3 * deltaWolf.position[d] - currentWolf.position[d]);
                        double X3 = deltaWolf.position[d] - A3 * D_delta;
                        
                        // New position update based on the average of the three leaders' suggestions
                        predictedPos[d] = (X1 + X2 + X3) / 3.0;
                    }
                    
					// Update and clamp position
					currentWolf.position[0] = clamp(predictedPos[0]);
					currentWolf.position[1] = clamp(predictedPos[1]);

					// Evaluate new fitness
					currentWolf.fitness = calculateFitness(currentWolf);

					// Save history
					currentWolf.saveHistory();
				}
				
				// 3. Re-sort the wolves to find Alpha, Beta, Delta for THIS iteration
				Arrays.sort(wolves, Comparator.comparingDouble(w -> w.fitness));
				alphaWolf = wolves[0];
				betaWolf = wolves[1];
				deltaWolf = wolves[2];
				
				// 4. Log after leaders are determined (consistent per-iteration leaders)
				for (int idx = 0; idx < wolves.length; idx++) {
					Wolf currentWolf = wolves[idx];
					file.write(String.format("%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.10f,%.4f,%.4f,%.10f\n",
							t + 1, idx + 1,
							currentWolf.position[0], currentWolf.position[1],
							alphaWolf.position[0], alphaWolf.position[1],
							betaWolf.position[0], betaWolf.position[1],
							deltaWolf.position[0], deltaWolf.position[1],
							currentWolf.fitness,
							alphaWolf.position[0], alphaWolf.position[1], alphaWolf.fitness));
				}
                
                if ((t + 1) % 50 == 0) {
                     System.out.printf("Iteration %d: Best Fitness: %.6f at (%.4f, %.4f)\n", 
                        t + 1, alphaWolf.fitness, alphaWolf.position[0], alphaWolf.position[1]);
                }

				// 5. Early stopping
				if (alphaWolf.fitness <= TOLERANCE) {
					System.out.printf("Converged at iteration %d with fitness %.10f at (%.6f, %.6f)\n",
						t + 1, alphaWolf.fitness, alphaWolf.position[0], alphaWolf.position[1]);
					break;
				}
            }

            System.out.printf("\nGWO finished after %d iterations.\n", NUM_ITERATIONS);
            System.out.printf("Final Alpha (Global Best) Position: (%.4f, %.4f), Fitness: %.6f\n", 
                alphaWolf.position[0], alphaWolf.position[1], alphaWolf.fitness);
            System.out.printf("Log file written to: %s\n", LOG_FILE);

        } catch (IOException e) {
            System.err.println("An error occurred while writing to the log file: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        // Quick sanity check for the Rosenbrock fitness implementation
        double f11 = fitness(1.0, 1.0);
        if (Math.abs(f11) > 1e-12) {
            System.err.printf("[WARN] Rosenbrock sanity check failed: f(1,1)=%.12f (expected 0)\n", f11);
        }
        System.out.printf("Rosenbrock f(1,1)=%.12f, f(0,0)=%.12f\n", f11, fitness(0.0, 0.0));
        Wolf[] wolves = initializeSwarm(scanner);
        scanner.close();

        runGWO(wolves);
    }
}
