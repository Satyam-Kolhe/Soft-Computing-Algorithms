import java.io.*;
import java.util.*;

public class FuzzyProjectRisk {

    // --- Configuration (Sets) ---
    private static final String[] ROLES = { "Analyst", "Developer" };
    private static final String[] TOOLS = { "SQL", "Python", "Git" };
    private static final String[] SUCCESS_FACTORS = { "Speed", "Quality" };
    private static final String CSV_FILE_NAME = "fuzzy_project_risk.csv";

    // --- R2: Tool -> Success (Fixed in Example) ---
    /*
     * R2 = [Speed, Quality]
     * [SQL]    [0.4, 0.9]
     * [Python] [0.7, 0.5]
     * [Git]    [0.9, 0.8]
     */
    public static double[][] createToolSuccessMatrix() {
        double[][] toolSuccess = {
            { 0.4, 0.9 }, // SQL -> Speed, Quality
            { 0.7, 0.5 }, // Python -> Speed, Quality
            { 0.9, 0.8 }  // Git -> Speed, Quality
        };
        return toolSuccess;
    }

    // --- Fuzzy Composition Operations ---

    /**
     * Max-Min Composition: R1 ∘ R2. Formula: max(min(R1[i][k], R2[k][j]))
     */
    public static double[][] maxMinComposition(double[][] R1, double[][] R2) {
        int rows = R1.length;
        int cols = R2[0].length;
        int common = R1[0].length;

        double[][] result = new double[rows][cols];

        for (int i = 0; i < rows; i++) { // Rows (Roles)
            for (int j = 0; j < cols; j++) { // Columns (Success Factors)
                double maxValue = 0.0;
                for (int k = 0; k < common; k++) { // Intermediate (Tools)
                    // Bottleneck: min(Role -> Tool, Tool -> Success)
                    double minValue = Math.min(R1[i][k], R2[k][j]); 
                    // Best Path: max over all Tools
                    maxValue = Math.max(maxValue, minValue);
                }
                result[i][j] = maxValue;
            }
        }
        return result;
    }

    /**
     * Max-Product Composition: R1 ∘ R2. Formula: max(R1[i][k] * R2[k][j])
     */
    public static double[][] maxProductComposition(double[][] R1, double[][] R2) {
        int rows = R1.length;
        int cols = R2[0].length;
        int common = R1[0].length;

        double[][] result = new double[rows][cols];

        for (int i = 0; i < rows; i++) { // Rows (Roles)
            for (int j = 0; j < cols; j++) { // Columns (Success Factors)
                double maxValue = 0.0;
                for (int k = 0; k < common; k++) { // Intermediate (Tools)
                    // Combined Effect: R1 * R2
                    double productValue = R1[i][k] * R2[k][j]; 
                    // Best Path: max over all Tools
                    maxValue = Math.max(maxValue, productValue);
                }
                result[i][j] = maxValue;
            }
        }
        return result;
    }

    // --- I/O and Utility ---

    public static double[][] getUserRoleToolInput(Scanner scanner) {
        System.out.println("\n=== User Input: Role -> Tool Proficiency (R1) ===");
        System.out.println("Enter membership values (0.0 to 1.0) for skill usage by role.");

        double[][] matrix = new double[ROLES.length][TOOLS.length];

        for (int i = 0; i < ROLES.length; i++) {
            System.out.println("\nFor Role: " + ROLES[i]);
            for (int j = 0; j < TOOLS.length; j++) {
                System.out.print("  Usage of " + TOOLS[j] + " (0.0-1.0): ");
                matrix[i][j] = scanner.nextDouble();
                matrix[i][j] = Math.max(0.0, Math.min(1.0, matrix[i][j])); // Clamp
            }
        }
        return matrix;
    }

    public static void printMatrix(double[][] matrix, String title,
                                   String[] rowLabels, String[] colLabels) {
        System.out.println("\n" + title + ":");
        System.out.printf("%12s", "");
        for (String col : colLabels) {
            System.out.printf("%10s", col);
        }
        System.out.println();

        for (int i = 0; i < matrix.length; i++) {
            System.out.printf("%12s", rowLabels[i]);
            for (int j = 0; j < matrix[i].length; j++) {
                System.out.printf("%10.3f", matrix[i][j]);
            }
            System.out.println();
        }
    }

    public static void exportToCSV(double[][] roleTool, double[][] toolSuccess,
                                   double[][] roleSuccessMM, double[][] roleSuccessMP) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(CSV_FILE_NAME))) {

            // --- R1: Role -> Tool ---
            writer.println("Role_to_Tool");
            writer.print("Role,");
            writer.println(String.join(",", TOOLS));
            for (int i = 0; i < ROLES.length; i++) {
                writer.print(ROLES[i] + ",");
                for (int j = 0; j < TOOLS.length; j++) {
                    writer.print(roleTool[i][j] + (j < TOOLS.length - 1 ? "," : ""));
                }
                writer.println();
            }

            // --- R2: Tool -> Success ---
            writer.println("\nTool_to_Success");
            writer.print("Tool,");
            writer.println(String.join(",", SUCCESS_FACTORS));
            for (int i = 0; i < TOOLS.length; i++) {
                writer.print(TOOLS[i] + ",");
                for (int j = 0; j < SUCCESS_FACTORS.length; j++) {
                    writer.print(toolSuccess[i][j] + (j < SUCCESS_FACTORS.length - 1 ? "," : ""));
                }
                writer.println();
            }

            // --- R3: Role -> Success (MaxMin) ---
            writer.println("\nRole_to_Success_MaxMin");
            writer.print("Role,");
            writer.println(String.join(",", SUCCESS_FACTORS));
            for (int i = 0; i < ROLES.length; i++) {
                writer.print(ROLES[i] + ",");
                for (int j = 0; j < SUCCESS_FACTORS.length; j++) {
                    writer.print(roleSuccessMM[i][j] + (j < SUCCESS_FACTORS.length - 1 ? "," : ""));
                }
                writer.println();
            }

            // --- R3: Role -> Success (MaxProduct) ---
            writer.println("\nRole_to_Success_MaxProduct");
            writer.print("Role,");
            writer.println(String.join(",", SUCCESS_FACTORS));
            for (int i = 0; i < ROLES.length; i++) {
                writer.print(ROLES[i] + ",");
                for (int j = 0; j < SUCCESS_FACTORS.length; j++) {
                    writer.print(roleSuccessMP[i][j] + (j < SUCCESS_FACTORS.length - 1 ? "," : ""));
                }
                writer.println();
            }
            System.out.println("\n[SUCCESS] Data exported to " + CSV_FILE_NAME);

        } catch (IOException e) {
            System.err.println("[ERROR] Error writing to CSV file: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Fuzzy Relational Composition: Project Risk Demo ===");
        System.out.println("Infers Project Success (Speed/Quality) from Team Role Tool Usage.");
        System.out.println("Sets: Roles (" + String.join("/", ROLES) + ") -> Tools (" + String.join("/", TOOLS) + ") -> Success (" + String.join("/", SUCCESS_FACTORS) + ")");

        // 1. Get R1 (Role -> Tool) from user input
        double[][] roleTool = getUserRoleToolInput(scanner);

        // 2. Get R2 (Tool -> Success) predefined
        double[][] toolSuccess = createToolSuccessMatrix();
        
        System.out.println("\n--- Predefined Tool -> Success (R2) Matrix ---");
        printMatrix(toolSuccess, "Tool Impact on Success Factors", TOOLS, SUCCESS_FACTORS);

        // 3. Perform fuzzy compositions
        System.out.println("\n=== Performing Fuzzy Composition (R1 o R2) ===");
        double[][] roleSuccessMaxMin = maxMinComposition(roleTool, toolSuccess);
        double[][] roleSuccessMaxProduct = maxProductComposition(roleTool, toolSuccess);

        // 4. Display results
        printMatrix(roleSuccessMaxMin, "Inferred Role -> Success (MAX-MIN)", ROLES, SUCCESS_FACTORS);
        printMatrix(roleSuccessMaxProduct, "Inferred Role -> Success (MAX-PRODUCT)", ROLES, SUCCESS_FACTORS);

        // 5. Export to CSV
        exportToCSV(roleTool, toolSuccess, roleSuccessMaxMin, roleSuccessMaxProduct);

        scanner.close();
    }
}
