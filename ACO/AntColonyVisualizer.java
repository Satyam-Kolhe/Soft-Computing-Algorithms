import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
// Import the classes we need to read from the file
import java.io.FileInputStream;
import java.io.ObjectInputStream;
// FIX: Removed the confusing imports
// import AntColonyOptimizer.AntTourResult;
// import AntColonyOptimizer.SimulationResult;

/**
 * AntColonyVisualizer handles the UI and animation.
 * It reads a pre-computed result file (aco_results.dat) and visualizes the data.
 * It does NOT contain any ACO logic itself.
 */
public class AntColonyVisualizer {
    
    // --- Visualization & Cost Constants (Must match Optimizer's) ---
    static final double[][] COST = {
        {0, 5, 15, 4},
        {5, 0, 4, 8},
        {15, 4, 0, 1},
        {4, 8, 1, 0}
    };
    static final int N = COST.length;
    
    static final int WIDTH = 1100, HEIGHT = 760;
    static final Point2D.Double[] NODE_POS = new Point2D.Double[] {
        new Point2D.Double(140, 160),
        new Point2D.Double(420, 110),
        new Point2D.Double(460, 360),
        new Point2D.Double(170, 440)
    };

    // --- Main UI Components ---
    private JFrame frame;
    private NetworkPanel netPanel;
    private ProbPanel probPanel;
    private JTextArea logArea;
    
    // Local copy of the pheromone matrix, loaded from the file
    private double[][] currentPheromone; 

    public AntColonyVisualizer() {
        // Initialize with an empty pheromone matrix.
        // It will be filled when the scenario runs and loads the file.
        this.currentPheromone = new double[N][N];
        for (int i=0; i<N; i++) for (int j=0; j<N; j++) currentPheromone[i][j] = 0.001;
        
        setupUI();
        // Start the scenario thread, which will load and play back the results.
        new Thread(this::runScenario).start();
    }

    // --- UI Setup (Same as before) ---
    void setupUI() {
        frame = new JFrame("ACO Playback Visualizer");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(WIDTH, HEIGHT);
        frame.setLayout(new BorderLayout());
        
        netPanel = new NetworkPanel();
        probPanel = new ProbPanel();
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setBackground(new Color(30, 30, 30)); 
        logArea.setForeground(new Color(180, 255, 180));
        logArea.setCaretColor(new Color(180, 255, 180));
        
        JScrollPane sp = new JScrollPane(logArea);
        sp.setPreferredSize(new Dimension(350, HEIGHT));
        sp.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 60)), 
            "Playback Log", 
            0, 0, new Font(Font.SANS_SERIF, Font.BOLD, 14), 
            new Color(200, 200, 200)));

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(new Color(35, 35, 35));
        right.add(probPanel, BorderLayout.NORTH);
        right.add(sp, BorderLayout.CENTER);

        frame.add(netPanel, BorderLayout.CENTER);
        frame.add(right, BorderLayout.EAST);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /**
     * NEW Scenario logic: Loads results from file and plays them back.
     */
    void runScenario() {
        log("=== Starting ACO Playback Scenario ===");
        log("Looking for 'aco_results.dat'...");
        
        // FIX: Use the full class name AntColonyOptimizer.SimulationResult
        AntColonyOptimizer.SimulationResult result;
        String INPUT_FILE = "aco_results.dat";

        // 1. Load the result file
        try (FileInputStream fis = new FileInputStream(INPUT_FILE);
             ObjectInputStream ois = new ObjectInputStream(fis)) {
            
            // FIX: Use the full class name AntColonyOptimizer.SimulationResult
            result = (AntColonyOptimizer.SimulationResult) ois.readObject();
            log("SUCCESS: Loaded results from " + INPUT_FILE);
            sleep(500);

        } catch (Exception e) {
            log("\n!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
            log("ERROR: Could not load 'aco_results.dat'");
            log("Please run 'java AntColonyOptimizer' first");
            log("to generate the results file.");
            log("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
            log("\nError details: " + e.getMessage());
            return; // Stop the scenario
        }

        // 2. Playback Phase 1: Given Ants
        log("\n--- Playback: 3 Given Ants ---");
        currentPheromone = result.pheromoneAfterGivenAnts; // Show this state
        for (int idx = 0; idx < result.givenAntPaths.size(); idx++) {
            int[] path = result.givenAntPaths.get(idx);
            log(String.format("Playing GIVEN ant %d path: %s", idx+1, AntColonyOptimizer.pathToString(path)));
            netPanel.animateAntAlongPath(path, Color.YELLOW, 700); 
            netPanel.repaint(); // Repaint to show latest pheromone
            sleep(500); 
        }

        // 3. Playback Phase 2: Evaporation
        log("\n--- Playback: Evaporation ---");
        // Set the "before" and "after" snapshots for the panel
        netPanel.setPheromoneSnapshot(result.pheromoneBeforeEvaporation, result.pheromoneAfterEvaporation);
        currentPheromone = result.pheromoneAfterEvaporation; // Set to final state for this step
        log("Applied evaporation. Pheromones updated.");
        netPanel.repaint();
        sleep(1000);

        // 4. Playback Phase 3: Transition Probabilities
        log("\n--- Playback: Transition Probabilities ---");
        probPanel.showTransitionMatrix(result.transitionProbabilities);
        sleep(1000);

        // 5. Playback Phase 4: Ant 4
        // NOTE: We can't show the step-by-step decision making,
        // but we can animate the *final path* and show the *final probabilities*.
        log("\n--- Playback: Ant 4 ---");
        log("Animating Ant 4's final computed path...");
        netPanel.animateAntAlongPath(result.ant4Result.tour, Color.ORANGE, 1200);
        log(String.format("Ant 4 Tour: %s (Length: %.4f)", 
            AntColonyOptimizer.pathToString(result.ant4Result.tour), result.ant4Result.length));
        // Show the summary of decisions
        probPanel.showStepProbabilities(result.ant4Result.stepProbabilities, result.ant4Result.selectedNodes, 4);
        currentPheromone = result.ant5Result.antNumber == 5 ? result.finalPheromoneMatrix : result.finalPheromoneMatrix; // A bit redundant, but sets final state
        netPanel.repaint();
        sleep(1000);

        // 6. Playback Phase 5: Ant 5
        log("\n--- Playback: Ant 5 ---");
        log("Animating Ant 5's final computed path...");
        netPanel.animateAntAlongPath(result.ant5Result.tour, Color.CYAN, 1200);
        log(String.format("Ant 5 Tour: %s (Length: %.4f)", 
            AntColonyOptimizer.pathToString(result.ant5Result.tour), result.ant5Result.length));
        // Show the summary of decisions
        probPanel.showStepProbabilities(result.ant5Result.stepProbabilities, result.ant5Result.selectedNodes, 5);
        currentPheromone = result.finalPheromoneMatrix; // Set to final state
        netPanel.repaint();
        sleep(1000);
        
        log("\n=== Playback complete ===");
    }

    // ---- UI helpers and panels (Mostly unchanged) ----

    void log(String s) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(s + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    void printPheromoneToLog(double[][] p) {
        // This is now less important as it's not logging live data,
        // but can be used for debugging.
        for (int i=0; i<p.length; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j=0; j<p[i].length; j++) {
                sb.append(String.format("%10.6f", p[i][j]));
            }
            log(sb.toString());
        }
    }

    static void sleep(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }


    class NetworkPanel extends JPanel {
        List<MovingAnt> movingAnts = Collections.synchronizedList(new ArrayList<>());
        int candidateFrom = -1;
        double[] candidateProbs = null;
        
        NetworkPanel() {
            setPreferredSize(new Dimension(WIDTH-350, HEIGHT));
            setBackground(new Color(35, 35, 35)); 
        }

        void setPheromoneSnapshot(double[][] before, double[][] after) {
            // We just care about the 'after' state for drawing
            currentPheromone = after; 
        }

        void highlightCandidateEdges(int from, double[] probs) {
            // This is no longer called step-by-step, but we leave it
            // in case we want to show it on hover (future feature)
            this.candidateFrom = from;
            this.candidateProbs = Arrays.copyOf(probs, probs.length);
            repaint();
        }

        void animateAntAlongPath(int[] path, Color color, int totalMs) {
            MovingAnt ant = new MovingAnt(path, color, totalMs);
            movingAnts.add(ant);
            ant.start();
            while (!ant.finished) sleep(30);
            movingAnts.remove(ant);
        }

        void animateSingleEdgeMove(int from, int to, Color color, int ms) {
            MovingAnt ant = new MovingAnt(new int[]{from,to}, color, ms);
            movingAnts.add(ant);
            ant.start();
            while (!ant.finished) sleep(20);
            movingAnts.remove(ant);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D)g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            double maxP = 1e-3; 
            for (int i=0;i<N;i++) for (int j=i+1;j<N;j++) maxP = Math.max(maxP, currentPheromone[i][j]);

            for (int i=0;i<N;i++) {
                for (int j=i+1;j<N;j++) {
                    Point2D.Double a = NODE_POS[i], b = NODE_POS[j];
                    double p = currentPheromone[i][j];
                    
                    float thickness = 1.5f + (float)((p/maxP) * 6.5f);
                    if (Double.isNaN(thickness) || thickness<=0) thickness = 1.5f;
                    
                    g.setStroke(new BasicStroke(thickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(new Color(60, 60, 90)); 
                    g.draw(new Line2D.Double(a, b));
                    
                    g.setFont(g.getFont().deriveFont(11f).deriveFont(Font.BOLD));
                    double midx = (a.x + b.x)/2.0 + 8;
                    double midy = (a.y + b.y)/2.0 - 8;
                    g.setColor(new Color(200, 200, 255)); 
                    g.drawString(String.format("P:%.4f", p), (int)midx, (int)midy);
                    g.setColor(new Color(255, 200, 200)); 
                    g.drawString(String.format("C:%.0f", COST[i][j]), (int)midx, (int)midy + 12);
                }
            }

            for (int i=0;i<N;i++) {
                Point2D.Double p = NODE_POS[i];
                int r = 25;
                Polygon hexagon = createHexagon((int)p.x, (int)p.y, r);
                g.setColor(new Color(60, 60, 60)); 
                g.fillPolygon(hexagon);
                g.setColor(new Color(150, 150, 150)); 
                g.setStroke(new BasicStroke(2));
                g.drawPolygon(hexagon);
                g.setFont(g.getFont().deriveFont(16f).deriveFont(Font.BOLD));
                g.setColor(Color.WHITE);
                g.drawString(String.valueOf(i), (int)p.x - 6, (int)p.y + 6);
            }

            synchronized (movingAnts) {
                for (MovingAnt ma : movingAnts) {
                    if (!ma.visible) continue;
                    Point2D.Double pos = ma.currentPosition();
                    if (pos == null) continue;
                    int rad = 10;
                    g.setColor(ma.color);
                    g.fillOval((int)pos.x - rad, (int)pos.y - rad, 2*rad, 2*rad);
                    g.setColor(Color.WHITE); 
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawOval((int)pos.x - rad, (int)pos.y - rad, 2*rad, 2*rad);
                }
            }
        }
        
        private Polygon createHexagon(int x, int y, int r) {
             Polygon p = new Polygon();
             for (int i = 0; i < 6; i++) {
                 double angle = 2 * Math.PI / 6 * i;
                 p.addPoint((int) (x + r * Math.cos(angle)), 
                            (int) (y + r * Math.sin(angle)));
             }
             return p;
        }

        class MovingAnt {
            int[] path; 
            Color color;
            long totalMs; 
            volatile boolean finished = false;
            boolean visible = true;
            long edgeStartTime;
            int edgeIndex = 0; 
            private final NetworkPanel networkPanel = NetworkPanel.this; 

            MovingAnt(int[] path, Color color, int totalMs) {
                this.path = Arrays.copyOf(path, path.length);
                this.color = color;
                this.totalMs = Math.max(150, totalMs);
            }

            Point2D.Double currentPosition() {
                if (edgeIndex >= path.length -1) {
                    return NODE_POS[path[path.length-1]];
                }
                Point2D.Double a = NODE_POS[path[edgeIndex]];
                Point2D.Double b = NODE_POS[path[edgeIndex+1]];
                long elapsed = System.currentTimeMillis() - edgeStartTime;
                long thisEdgeMs = computeEdgeMs(edgeIndex);
                double t = Math.min(1.0, (double)elapsed / thisEdgeMs);
                return new Point2D.Double(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t);
            }

            long computeEdgeMs(int idx) {
                double totalCost = 0.0;
                for (int i=0;i<path.length-1;i++) totalCost += COST[path[i]][path[i+1]];
                if (totalCost <= 0.0) return Math.max(120, totalMs / Math.max(1, path.length-1));
                double edgeCost = COST[path[idx]][path[idx+1]];
                return Math.max(100, (long)((edgeCost / totalCost) * totalMs));
            }

            void start() {
                Thread t = new Thread(() -> {
                    edgeIndex = 0;
                    edgeStartTime = System.currentTimeMillis();
                    while (edgeIndex < path.length - 1) {
                        long thisEdgeMs = computeEdgeMs(edgeIndex);
                        long target = edgeStartTime + thisEdgeMs;
                        while (System.currentTimeMillis() < target) {
                            repaintOnEDT();
                            sleep(20);
                        }
                        edgeIndex++;
                        edgeStartTime = System.currentTimeMillis();
                    }
                    finished = true;
                    repaintOnEDT();
                });
                t.setDaemon(true);
                t.start();
            }

            void repaintOnEDT() {
                SwingUtilities.invokeLater(networkPanel::repaint);
            }
        }
    } // end NetworkPanel

    class ProbPanel extends JPanel {
        double[][] transMatrix = null;
        List<double[]> stepProbs = null;
        List<Integer> selections = null;
        int antNumber = 0;

        ProbPanel() {
            setPreferredSize(new Dimension(350, 200)); 
            setBackground(new Color(30, 30, 30)); 
            setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 60)), 
                "ACO Decision Playback", 
                0, 0, new Font(Font.SANS_SERIF, Font.BOLD, 14), 
                new Color(200, 200, 200)));
        }

        void showTransitionMatrix(double[][] tm) {
            this.transMatrix = tm;
            this.stepProbs = null;
            this.selections = null;
            this.antNumber = 0;
            repaintOnEDT();
        }

        // This method is no longer used, as we don't show live step-by-step probabilities
        void showProbsForStep(int from, double[] probs, int antNum) {
             // We now use showStepProbabilities instead
        }
        
        void showStepProbabilities(List<double[]> steps, List<Integer> selected, int antNum) {
            this.stepProbs = steps;
            this.selections = selected;
            this.transMatrix = null; // Clear the matrix view
            this.antNumber = antNum;
            repaintOnEDT();
        }

        void repaintOnEDT() {
            SwingUtilities.invokeLater(this::repaint);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D)g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            int w = getWidth(), h = getHeight();
            int pad = 10;
            int y = pad + 18;
            g.setColor(new Color(200, 200, 200));

            // State 1: Show Transition Matrix
            if (transMatrix != null) {
                g.drawString("Transition Matrix (Pheromone/Cost Influence):", pad, y);
                y += 10;
                int cellW = (w - 3*pad) / N;
                g.setFont(g.getFont().deriveFont(11f));
                for (int i=0;i<N;i++) {
                    for (int j=0;j<N;j++) {
                        String s = (i==j) ? "-" : String.format("%.3f", transMatrix[i][j]);
                        g.drawString(s, pad + j*cellW, y + i*14 + 12);
                    }
                }
                return;
            }
            
            // State 2: Show Final Step Summaries
            if (stepProbs != null) {
                g.setFont(g.getFont().deriveFont(Font.BOLD, 14f));
                g.drawString(String.format("Ant %d Decision Summary:", antNumber), pad, y);
                y += 18;
                g.setFont(g.getFont().deriveFont(12f));
                int stepH = 20;
                
                for (int s=0; s<stepProbs.size(); s++) {
                    // We only show the summary, not the full probability bars
                    int selectedNode = selections.size()>s ? selections.get(s) : -1;
                    String status = selectedNode != -1 ? "Selected: " + selectedNode : "Failed Selection";
                    g.setColor(new Color(180, 255, 180));
                    g.drawString(String.format("Step %d: %s", s+1, status), pad, y + s*stepH);
                }
                return;
            }

            // Default state
            g.drawString("Waiting for data...", pad, y);
        }
    }

    // ---- main entry ----
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AntColonyVisualizer());
    }
}
// ```

// ### How to Run This:

// Your workflow will now be:

// 1.  **Compile Both Programs:**
//     ```bash
//     javac AntColonyOptimizer.java AntColonyVisualizer.java
//     ```

// 2.  **Run the Optimizer:**
//     ```bash
//     java AntColonyOptimizer
//     ```
//     *(This will run, print a lot of text to your terminal, and create the file `aco_results.dat`)*

// 3.  **Run the Visualizer:**
//     ```bash
//     java AntColonyVisualizer