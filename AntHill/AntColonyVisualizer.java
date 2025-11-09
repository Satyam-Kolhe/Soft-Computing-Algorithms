import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

public class AntColonyVisualizer {
    static final double[][] COST = {
        {0, 5, 15, 4},
        {5, 0, 4, 8},
        {15, 4, 0, 1},
        {4, 8, 1, 0}
    };
    static final int N = COST.length;
    static final double ALPHA = 1.0;
    static final double BETA  = 2.0;
    static final double Q     = 1.0;
    static final double RHO   = 0.20;
    static final Random RAND = new Random(12345); // deterministic for roulette

    // Ant 1, Ant 2, Ant 3 are the given paths
    static final List<int[]> GIVEN_ANTS = Arrays.asList(
        new int[]{0,1,2,1,0},
        new int[]{0,2,0},
        new int[]{0,3,2,3,0}
    );
    
    // visualization constants
    static final int WIDTH = 1100, HEIGHT = 760;
    static final Point2D.Double[] NODE_POS = new Point2D.Double[] {
        new Point2D.Double(140, 160),
        new Point2D.Double(420, 110),
        new Point2D.Double(460, 360),
        new Point2D.Double(170, 440)
    };

    // UI components (set up later)
    JFrame frame;
    NetworkPanel netPanel;
    ProbPanel probPanel;
    JTextArea logArea;

    // pheromone matrix (symmetric)
    double[][] pher;
    
    // constructor sets up UI and runs animation sequence in background thread
    public AntColonyVisualizer() {
        pher = new double[N][N];
        // Initialize pheromone to a small starting value
        for (int i=0;i<N;i++) for (int j=0;j<N;j++) if(i!=j) pher[i][j] = 0.001; 
        
        setupUI();
        new Thread(this::runScenario).start();
    }

    // --- UI Setup (Custom Design) ---
    void setupUI() {
        frame = new JFrame("ACO Visualizer (5 Ants, Redesigned)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(WIDTH, HEIGHT);
        frame.setLayout(new BorderLayout());
        
        // --- Network Panel (Left Side) ---
        netPanel = new NetworkPanel();
        
        // --- Right Panel Setup ---
        probPanel = new ProbPanel();
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setBackground(new Color(30, 30, 30)); // Dark background
        logArea.setForeground(new Color(180, 255, 180)); // Light green text
        logArea.setCaretColor(new Color(180, 255, 180));
        
        JScrollPane sp = new JScrollPane(logArea);
        sp.setPreferredSize(new Dimension(350, HEIGHT));
        sp.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 60)), 
            "Simulation Log", 
            0, 0, new Font(Font.SANS_SERIF, Font.BOLD, 14), 
            new Color(200, 200, 200))); // Light gray title

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(new Color(35, 35, 35));
        right.add(probPanel, BorderLayout.NORTH);
        right.add(sp, BorderLayout.CENTER);

        frame.add(netPanel, BorderLayout.CENTER);
        frame.add(right, BorderLayout.EAST);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // ---- main scenario logic (runs in non-EDT thread) ----
    void runScenario() {
        log("=== Starting 5 Ant ACO Scenario ===");
        
        // 1) animate and deposit for each of the 3 given ants
        for (int idx = 0; idx < GIVEN_ANTS.size(); idx++) {
            int[] path = GIVEN_ANTS.get(idx);
            log(String.format("Running GIVEN ant %d path: %s", idx+1, pathToString(path)));
            netPanel.animateAntAlongPath(path, Color.YELLOW, 700); // animate
            addPheromoneFromPath(pher, path, pathLength(path));
            log(String.format(" Ant %d deposit applied.", idx+1));
            netPanel.repaint();
            sleep(500); // small pause after deposit
        }

        log("\nPheromone AFTER 3 ants (before evaporation):");
        printPheromoneToLog(pher);

        // 2) apply evaporation, update UI
        double[][] beforeEvap = copyMatrix(pher);
        applyEvaporation(pher, RHO);
        log(String.format("%nApplied evaporation RHO=%.2f", RHO));
        printPheromoneToLog(pher);
        netPanel.setPheromoneSnapshot(beforeEvap, pher); // before & after for visualization
        netPanel.repaint();

        // 3) compute transition probabilities (for info)
        double[][] transProb = computeTransitionProbabilities(pher, COST, ALPHA, BETA);
        probPanel.showTransitionMatrix(transProb);
        sleep(1000);

        // 4) Build and animate 4th ant with deterministic roulette
        runAntStepByStep(pher, COST, 4, Color.ORANGE, 1200); // Ant 4 (Redesigned color)
        
        // 5) Build and animate 5th ant (new requirement)
        runAntStepByStep(pher, COST, 5, Color.CYAN, 1200); // Ant 5 (New ant)

        log("\n=== Scenario complete ===");
    }
    
    // Helper to run Ant 4 and Ant 5 scenarios
    void runAntStepByStep(double[][] currentPher, double[][] cost, int antNum, Color color, int msPerEdge) {
        log(String.format("\nBuilding and running Ant %d (start at node 0) with deterministic Random(12345)", antNum));
        List<double[]> stepProbs = new ArrayList<>();
        List<Integer> selected = new ArrayList<>();
        
        // Note: We use the same RAND seed, so Ant 4 and Ant 5 will be deterministic if run sequentially
        // The random number stream continues from the end of Ant 4's selection.
        int[] tour = buildTourWithLoggingAndAnimation(currentPher, cost, 0, ALPHA, BETA, stepProbs, selected, color, msPerEdge);
        
        double L = tourLength(tour);
        log(String.format("%nAnt %d completed tour: %s  length=%.6f", antNum, pathToString(tour), L));
        double deposit = (L>0) ? Q / L : 0.0;
        addPheromoneFromAnt(currentPher, tour, L);
        log(String.format("Ant %d deposit=%.6f applied. Final pheromones:", antNum, deposit));
        netPanel.repaint();
        printPheromoneToLog(currentPher);
        probPanel.showStepProbabilities(stepProbs, selected, antNum);
    }


    // ---- helper methods for ACO math ----
    double pathLength(int[] p) {
        double s = 0;
        for (int i = 0; i < p.length - 1; i++) s += COST[p[i]][p[i+1]];
        return s;
    }
    double tourLength(int[] tour) {
        double s=0;
        for (int i=0;i<tour.length-1;i++) s += COST[tour[i]][tour[i+1]];
        return s;
    }
    void addPheromoneFromPath(double[][] pher, int[] path, double length) {
        if (length <= 0) return;
        double dep = Q / length;
        for (int i = 0; i < path.length - 1; i++) {
            int a = path[i], b = path[i+1];
            pher[a][b] += dep;
            pher[b][a] += dep;
        }
    }
    void addPheromoneFromAnt(double[][] pher, int[] tour, double length) {
        if (length <= 0) return;
        double dep = Q / length;
        for (int i = 0; i < tour.length - 1; i++) {
            int a = tour[i], b = tour[i+1];
            pher[a][b] += dep;
            pher[b][a] += dep;
        }
    }
    void applyEvaporation(double[][] pher, double rho) {
        for (int i=0;i<pher.length;i++) for (int j=0;j<pher.length;j++) pher[i][j] *= (1.0 - rho);
    }
    double[][] computeTransitionProbabilities(double[][] pher, double[][] cost, double alpha, double beta) {
        int n = pher.length;
        double[][] prob = new double[n][n];
        for (int i=0;i<n;i++) {
            double sum = 0.0;
            double[] w = new double[n];
            for (int j=0;j<n;j++) {
                if (i==j) continue;
                double tau = Math.pow(pher[i][j], alpha);
                double eta = (cost[i][j] > 0) ? Math.pow(1.0 / cost[i][j], beta) : 0.0;
                w[j] = tau * eta;
                sum += w[j];
            }
            if (sum <= 0.0) {
                for (int j=0;j<n;j++) if (i!=j) prob[i][j] = 1.0/(n-1);
            } else {
                for (int j=0;j<n;j++) prob[i][j] = w[j] / sum;
            }
        }
        return prob;
    }

    // Builds the ant tour with logging and *animated movement*. Returns cyclic tour (last==start).
    int[] buildTourWithLoggingAndAnimation(double[][] pher, double[][] cost, int start, double alpha, double beta,
                                            List<double[]> stepProbs, List<Integer> selectedNodes, Color color, int msPerEdge) {
        boolean[] visited = new boolean[N];
        int[] tour = new int[N+1];
        int cur = start;
        tour[0] = cur;
        visited[cur] = true;

        for (int step=1; step < N; step++) {
            double sum=0.0;
            double[] weights = new double[N];
            for (int j=0;j<N;j++) {
                if (!visited[j]) {
                    double tau = Math.pow(pher[cur][j], alpha);
                    double eta = (cost[cur][j] > 0) ? Math.pow(1.0 / cost[cur][j], beta) : 0.0;
                    double w = tau * eta;
                    weights[j] = w;
                    sum += w;
                } else weights[j] = 0.0;
            }
            double[] probs = new double[N];
            if (sum <= 0.0) {
                int cnt=0; for (int j=0;j<N;j++) if (!visited[j]) cnt++;
                for (int j=0;j<N;j++) if (!visited[j]) probs[j]=1.0/cnt;
            } else {
                for (int j=0;j<N;j++) if (!visited[j]) probs[j] = weights[j]/sum;
            }

            stepProbs.add(Arrays.copyOf(probs, probs.length));

            final int fromNode = cur;
            final double[] probsCopy = Arrays.copyOf(probs, probs.length);

            // Show probabilities in UI using final copies
            SwingUtilities.invokeLater(() -> {
                probPanel.showProbsForStep(fromNode, probsCopy);
                netPanel.highlightCandidateEdges(fromNode, probsCopy);
            });

            sleep(msPerEdge / 2); // small pause so user sees probabilities

            int next = rouletteSelect(probs);
            if (next == -1) { for (int j=0;j<N;j++) if (!visited[j]) { next = j; break; } }

            selectedNodes.add(next);
            log(String.format("Step %d from %d selected %d (r=%.4f)", step, cur, next, rouletteValue));

            // animate ant moving from cur to next
            netPanel.animateSingleEdgeMove(cur, next, color, msPerEdge);

            tour[step] = next;
            visited[next] = true;
            cur = next;
        }
        // return to start (close tour)
        netPanel.animateSingleEdgeMove(cur, start, color, msPerEdge);
        tour[N] = start;
        return tour;
    }

    // Variable to log the random number used in roulette select
    double rouletteValue = 0.0; 
    int rouletteSelect(double[] probs) {
        double sum = 0.0; for (double p: probs) sum += p;
        if (sum <= 0.0) return -1;
        double r = RAND.nextDouble();
        rouletteValue = r; // Log the random number
        r *= sum;
        double acc = 0.0;
        for (int i=0;i<probs.length;i++) {
            acc += probs[i];
            if (acc >= r) return i;
        }
        return -1;
    }

    // ---- UI helpers and panels ----

    // network drawing panel (edges, nodes, ants)
    class NetworkPanel extends JPanel {
        // dynamic variables
        List<MovingAnt> movingAnts = Collections.synchronizedList(new ArrayList<>());
        int candidateFrom = -1;
        double[] candidateProbs = null;
        double[][] lastShownPher = null; // references current pher for thickness

        NetworkPanel() {
            setPreferredSize(new Dimension(WIDTH-350, HEIGHT));
            setBackground(new Color(35, 35, 35)); // Dark background
            lastShownPher = new double[N][N];
        }

        void setPheromoneSnapshot(double[][] before, double[][] after) {
            lastShownPher = copyMatrix(after);
        }

        void highlightCandidateEdges(int from, double[] probs) {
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

            // determine max pheromone to scale thickness
            double maxP = 1e-3; // Start from a low value since initial pher = 0.001
            for (int i=0;i<N;i++) for (int j=i+1;j<N;j++) maxP = Math.max(maxP, pher[i][j]);

            // draw edges
            for (int i=0;i<N;i++) {
                for (int j=i+1;j<N;j++) {
                    Point2D.Double a = NODE_POS[i], b = NODE_POS[j];
                    double p = pher[i][j];
                    
                    // Scale thickness based on pheromone: Min 1.5f, Max 8.0f
                    float thickness = 1.5f + (float)((p/maxP) * 6.5f);
                    if (Double.isNaN(thickness) || thickness<=0) thickness = 1.5f;
                    
                    g.setStroke(new BasicStroke(thickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    
                    // Draw base edge (dark gray/blue)
                    g.setColor(new Color(60, 60, 90)); 
                    g.draw(new Line2D.Double(a, b));
                    
                    // Overlay highlighting for candidate edges
                    if (candidateFrom == i || candidateFrom == j) {
                         int other = (candidateFrom == i) ? j : i;
                         if (candidateProbs != null && candidateProbs[other] > 1e-12) {
                            float alpha = (float)Math.min(1.0, candidateProbs[other] * 4f + 0.1f);
                            g.setColor(new Color(255, 120, 0, (int)(alpha*255))); // Orange-red highlight
                            g.setStroke(new BasicStroke(thickness + 1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            g.draw(new Line2D.Double(a, b));
                         }
                    }
                    
                    // draw small pheromone labels on edges
                    g.setFont(g.getFont().deriveFont(11f).deriveFont(Font.BOLD));
                    double midx = (a.x + b.x)/2.0 + 8; // Offset label
                    double midy = (a.y + b.y)/2.0 - 8;
                    g.setColor(new Color(200, 200, 255)); // Light blue text
                    g.drawString(String.format("P:%.4f", p), (int)midx, (int)midy);
                    g.setColor(new Color(255, 200, 200)); // Light red text
                    g.drawString(String.format("C:%.0f", COST[i][j]), (int)midx, (int)midy + 12);
                }
            }

            // draw nodes (Hexagons)
            for (int i=0;i<N;i++) {
                Point2D.Double p = NODE_POS[i];
                int r = 25;
                Polygon hexagon = createHexagon((int)p.x, (int)p.y, r);
                
                g.setColor(new Color(60, 60, 60)); // Darker fill
                g.fillPolygon(hexagon);
                g.setColor(new Color(150, 150, 150)); // Gray border
                g.setStroke(new BasicStroke(2));
                g.drawPolygon(hexagon);
                
                g.setFont(g.getFont().deriveFont(16f).deriveFont(Font.BOLD));
                g.setColor(Color.WHITE);
                String label = String.valueOf(i);
                g.drawString(label, (int)p.x - 6, (int)p.y + 6);
            }

            // draw moving ants
            synchronized (movingAnts) {
                for (MovingAnt ma : movingAnts) {
                    if (!ma.visible) continue;
                    Point2D.Double pos = ma.currentPosition();
                    if (pos == null) continue;
                    int rad = 10;
                    g.setColor(ma.color);
                    g.fillOval((int)pos.x - rad, (int)pos.y - rad, 2*rad, 2*rad);
                    g.setColor(Color.WHITE); // White ant border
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


        // moving ant inner class: animates along provided node sequence (simple linear interpolation)
        class MovingAnt {
            int[] path; 
            Color color;
            long totalMs; 
            volatile boolean finished = false;
            boolean visible = true;
            long startedAt;
            int edgeIndex = 0; 
            long edgeStartTime;

            MovingAnt(int[] path, Color color, int totalMs) {
                this.path = Arrays.copyOf(path, path.length);
                this.color = color;
                this.totalMs = Math.max(150, totalMs);
            }

            Point2D.Double currentPosition() {
                if (edgeIndex >= path.length -1) {
                    Point2D.Double p = NODE_POS[path[path.length-1]];
                    return new Point2D.Double(p.x, p.y);
                }
                Point2D.Double a = NODE_POS[path[edgeIndex]];
                Point2D.Double b = NODE_POS[path[edgeIndex+1]];
                long now = System.currentTimeMillis();
                long elapsed = now - edgeStartTime;
                long thisEdgeMs = computeEdgeMs(edgeIndex);
                double t = Math.min(1.0, (double)elapsed / thisEdgeMs);
                double x = a.x + (b.x - a.x) * t;
                double y = a.y + (b.y - a.y) * t;
                return new Point2D.Double(x, y);
            }

            long computeEdgeMs(int idx) {
                double totalCost = 0.0;
                for (int i=0;i<path.length-1;i++) totalCost += COST[path[i]][path[i+1]];
                if (totalCost <= 0.0) return Math.max(120, totalMs / Math.max(1, path.length-1));
                double edgeCost = COST[path[idx]][path[idx+1]];
                double frac = edgeCost / totalCost;
                long ms = Math.max(100, (long)(frac * totalMs));
                return ms;
            }

            void start() {
                Thread t = new Thread(() -> {
                    startedAt = System.currentTimeMillis();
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
                SwingUtilities.invokeLater(() -> repaint());
            }
        }
    } // end NetworkPanel

    // panel to show probabilities matrix and step-by-step bars
    class ProbPanel extends JPanel {
        double[][] transMatrix = null;
        List<double[]> stepProbs = null;
        List<Integer> selections = null;
        int currentFrom = -1;
        double[] currentProbs = null;
        int antNumber = 0;

        ProbPanel() {
            setPreferredSize(new Dimension(350, 200)); // Reduced height
            setBackground(new Color(30, 30, 30)); // Dark background
            setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 60)), 
                "ACO Decision Process", 
                0, 0, new Font(Font.SANS_SERIF, Font.BOLD, 14), 
                new Color(200, 200, 200)));
        }

        void showTransitionMatrix(double[][] tm) {
            this.transMatrix = tm;
            this.stepProbs = null;
            this.selections = null;
            this.currentFrom = -1;
            this.currentProbs = null;
            this.antNumber = 0;
            repaintOnEDT();
        }

        void showProbsForStep(int from, double[] probs) {
            this.currentFrom = from;
            this.currentProbs = Arrays.copyOf(probs, probs.length);
            this.stepProbs = null;
            repaintOnEDT();
        }
        
        void showStepProbabilities(List<double[]> steps, List<Integer> selected, int antNum) {
            this.stepProbs = steps;
            this.selections = selected;
            this.currentFrom = -1;
            this.currentProbs = null;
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

            // --- State 1: Show Transition Matrix (After Evaporation) ---
            if (transMatrix != null && stepProbs == null && currentProbs == null) {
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
            
            // --- State 2: Show Probabilities for Current Step (During Ant 4/5 Movement) ---
            if (currentProbs != null) {
                g.drawString(String.format("Ant %d Step: Node %d -> ?", antNumber, currentFrom), pad, y);
                y += 18;
                int barW = w - 2*pad;
                int barH = 18;
                g.setFont(g.getFont().deriveFont(Font.BOLD, 14f));
                for (int i=0;i<N;i++) {
                    double v = currentProbs[i];
                    int bw = (int)(v * barW);
                    
                    // Draw light background bar
                    g.setColor(new Color(50, 50, 50));
                    g.fillRect(pad, y, barW, barH);
                    
                    // Draw foreground probability bar
                    if (bw>0) {
                        g.setColor(new Color(255, 120, 0)); // Bright Orange
                        g.fillRect(pad, y, bw, barH);
                    }
                    
                    // Draw box and label
                    g.setColor(new Color(180, 180, 180));
                    g.drawRect(pad, y, barW, barH);
                    g.drawString(String.format("To Node %d: %.4f", i, v), pad + 8, y + barH - 4);
                    y += barH + 6;
                }
                return;
            }

            // --- State 3: Show Final Step Summaries (After Ant 4/5 Finishes) ---
            if (stepProbs != null) {
                g.setFont(g.getFont().deriveFont(Font.BOLD, 14f));
                g.drawString(String.format("Ant %d Decision Summary:", antNumber), pad, y);
                y += 18;
                g.setFont(g.getFont().deriveFont(12f));
                
                int stepH = 20;
                
                for (int s=0; s<stepProbs.size(); s++) {
                    int selectedNode = selections.size()>s ? selections.get(s) : -1;
                    String status = selectedNode != -1 ? "Selected: " + selectedNode : "Failed Selection";
                    
                    g.setColor(new Color(180, 255, 180));
                    g.drawString(String.format("Step %d: %s", s+1, status), pad, y + s*stepH);
                }
                return;
            }
        }
    }

    // ---- utility functions ----
    void log(String s) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(s + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    void printPheromoneToLog(double[][] p) {
        for (int i=0;i<p.length;i++) {
            StringBuilder sb = new StringBuilder();
            for (int j=0;j<p[i].length;j++) {
                sb.append(String.format("%10.6f", p[i][j]));
            }
            log(sb.toString());
        }
    }

    String pathToString(int[] p) {
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<p.length;i++) {
            sb.append(p[i]);
            if (i < p.length-1) sb.append("->");
        }
        return sb.toString();
    }

    static double[][] copyMatrix(double[][] m) {
        double[][] r = new double[m.length][m[0].length];
        for (int i=0;i<m.length;i++) r[i] = Arrays.copyOf(m[i], m[i].length);
        return r;
    }

    static void sleep(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    // ---- main entry ----
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AntColonyVisualizer());
    }
}
