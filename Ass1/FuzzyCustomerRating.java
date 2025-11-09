import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

/**
 * FuzzyCustomerRating: Performs and logs four core fuzzy set operations 
 * (Union, Intersection, Complement, Bounded Sum) on customer rating data.
 */
public class FuzzyCustomerRating {

    private static final String CSV_FILE_NAME = "fuzzy_rating_data_4ops.csv";
    
    // --- Fuzzy Operators (T-norms and T-conorms) ---

    public static double fuzzyUnion(double a, double b) {
        // Standard Fuzzy Union (Maximum T-conorm): OR operation
        return Math.max(a, b);
    }

    public static double fuzzyIntersection(double a, double b) {
        // Standard Fuzzy Intersection (Minimum T-norm): AND operation
        return Math.min(a, b);
    }

    public static double fuzzyComplement(double a) {
        // Standard Fuzzy Complement (Zadeh's): NOT operation
        return 1.0 - a;
    }

    public static double fuzzyBoundedSum(double a, double b) {
        // Bounded Sum T-conorm: Alternative OR operation
        return Math.min(1.0, a + b);
    }

    // --- Main Logic ---

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== FUZZY CUSTOMER RATING ANALYSIS ===");
        System.out.println("Input: Membership degrees (0.0 to 1.0) for sets derived from a 0-10 score.");

        // We will evaluate 4 applicants for a concise example
        int numCustomers = 4;
        String[] applicantNames = {"Amy", "Ben", "Celia", "David"};
        double[] greatRating = new double[numCustomers];
        double[] poorRating = new double[numCustomers];

        // Hardcoding input for quick demonstration, but allowing user input loop
        for (int i = 0; i < numCustomers; i++) {
            System.out.println("\n--- Customer " + applicantNames[i] + " ---");
            System.out.print("Membership in 'Great Rating' (0.0-1.0): ");
            double great = scanner.nextDouble();
            greatRating[i] = great;

            System.out.print("Membership in 'Poor Rating' (0.0-1.0): ");
            double poor = scanner.nextDouble();
            poorRating[i] = poor;
        }
        
        // 1. Calculate all operation results
        double[] unionResults = new double[numCustomers];
        double[] intersectionResults = new double[numCustomers];
        double[] complementResults = new double[numCustomers];
        double[] boundedSumResults = new double[numCustomers];
        
        for (int i = 0; i < numCustomers; i++) {
            unionResults[i] = fuzzyUnion(greatRating[i], poorRating[i]);
            intersectionResults[i] = fuzzyIntersection(greatRating[i], poorRating[i]);
            complementResults[i] = fuzzyComplement(greatRating[i]);
            boundedSumResults[i] = fuzzyBoundedSum(greatRating[i], poorRating[i]);
        }

        // 2. Display the detailed summary table immediately
        displaySummaryTable(applicantNames, greatRating, poorRating, 
                            unionResults, intersectionResults, complementResults, boundedSumResults, numCustomers);
                            
        // 3. Print Sequential Results (as previously requested)
        printOperationResults(applicantNames, unionResults, intersectionResults, complementResults, boundedSumResults, numCustomers);

        // 4. Export data for Python visualization
        exportToCSV(applicantNames, greatRating, poorRating, unionResults, intersectionResults, complementResults, boundedSumResults, numCustomers);

        scanner.close();
        
        System.out.println("\n[INFO] Run 'python rating_visualizer_4ops.py' to see the plots.");
    }
    
    /**
     * Prints a clean, structured table summarizing all input and output operations.
     */
    private static void displaySummaryTable(String[] names, double[] great, double[] poor, 
                                            double[] union, double[] intersection, double[] complement, 
                                            double[] boundedSum, int count) {
        
        System.out.println("\n" + "=".repeat(120));
        System.out.println("FUZZY OPERATIONS SUMMARY TABLE");
        System.out.println("=".repeat(120));

        // Print header - FIXED: Escaped all backslashes (\\) needed for symbols.
        System.out.printf("%-10s | %-12s | %-12s | %-12s | %-12s | %-12s | %-12s%n",
                          "Customer", "Great (\\mu_G)", "Poor (\\mu_P)", 
                          "Union (\\cup)", "Intersection (\\cap)", "Complement (\\neg \\mu_G)", "Bounded Sum (+)");
        System.out.println("-".repeat(120));

        // Print data rows
        for (int i = 0; i < count; i++) {
            System.out.printf("%-10s | %-12.3f | %-12.3f | %-12.3f | %-12.3f | %-12.3f | %-12.3f%n",
                              names[i], great[i], poor[i], 
                              union[i], intersection[i], complement[i], boundedSum[i]);
        }
        System.out.println("=".repeat(120));
    }


    /**
     * Prints the results of the four fuzzy operations one after the other (Sequential Output).
     */
    private static void printOperationResults(String[] names, double[] union, double[] intersection, 
                                              double[] complement, double[] boundedSum, int count) {
        System.out.println("\n=== SEQUENTIAL OPERATION RESULTS ===");
        for (int i = 0; i < count; i++) {
            System.out.println(names[i]);
            System.out.println("Union (OR): " + String.format("%.3f", union[i]));
            System.out.println("Intersection (AND): " + String.format("%.3f", intersection[i]));
            System.out.println("Complement (NOT Great): " + String.format("%.3f", complement[i]));
            System.out.println("Bounded Sum (+): " + String.format("%.3f", boundedSum[i]));
            System.out.println("---");
        }
    }

    /**
     * Export data to CSV file including all four operations.
     */
    public static void exportToCSV(String[] names, double[] great, double[] poor, 
                                   double[] union, double[] intersection, double[] complement, 
                                   double[] boundedSum, int count) {
        try {
            FileWriter writer = new FileWriter(CSV_FILE_NAME);
            writer.write("Name,GreatRating,PoorRating,Union,Intersection,Complement,BoundedSum,Decision\n");

            for (int i = 0; i < count; i++) {
                String decision;
                if (great[i] >= 0.7) {
                    decision = "Excellent";
                } else if (great[i] >= 0.4) {
                    decision = "Mixed";
                } else {
                    decision = "Poor";
                }

                String dataRow = String.format("%s,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%s\n",
                        names[i], great[i], poor[i], union[i], intersection[i], complement[i], boundedSum[i], decision);
                writer.write(dataRow);
            }

            writer.close();
            System.out.println("[SUCCESS] Data exported to '" + CSV_FILE_NAME + "' for visualization.");

        } catch (IOException e) {
            System.err.println("[ERROR] Could not export to CSV: " + e.getMessage());
        }
    }
}
