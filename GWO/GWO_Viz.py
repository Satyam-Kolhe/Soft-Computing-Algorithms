import pandas as pd
import numpy as np
import matplotlib.pyplot as plt
import matplotlib.animation as animation
from mpl_toolkits.mplot3d import Axes3D
from matplotlib.widgets import Slider, Button, CheckButtons
import os

# --- Configuration for GWO ---
LOG_FILE = "gwo_wolf_log_rosenbrock.txt"
AGENT_TYPE = "Wolf"
NUM_AGENTS = 8
SKIP_FRAMES = 5  # Plot every 5th frame for smoother animation
Z_MAX_CLIP = 200  # Clip Z-axis for better visibility

# --- Rosenbrock Function ---
def rosenbrock_function(x, y):
    """The Rosenbrock function being minimized."""
    return (1 - x)**2 + 100 * (y - x**2)**2

# --- Data Loading ---
def load_data(filename):
    if not os.path.exists(filename):
        print(f"Error: Log file '{filename}' not found.")
        print("Please run the Java GWO program first.")
        return None
    
    df = pd.read_csv(filename)
    print(f"Loaded data with {len(df)} rows")
    print(f"Columns: {df.columns.tolist()}")
    
    # Filter data for smoother animation
    df_filtered = df[df['Iteration'] % SKIP_FRAMES == 0].reset_index(drop=True)
    
    # Prefer provided GlobalBest if present for convergence
    if 'GlobalBest_Fitness' in df.columns:
        df_filtered['GlobalBest_Fitness'] = df_filtered['GlobalBest_Fitness']
        df_filtered['GlobalBest_X'] = df_filtered.get('GlobalBest_X', np.nan)
        df_filtered['GlobalBest_Y'] = df_filtered.get('GlobalBest_Y', np.nan)
    
    # Clip fitness values for better visibility
    df_filtered['Fitness_Clipped'] = df_filtered['Fitness'].clip(upper=Z_MAX_CLIP)
    
    max_iteration = df['Iteration'].max()
    
    print(f"\n--- 3D Animation Setup ({AGENT_TYPE}s) ---")
    print(f"Total Iterations in Log: {max_iteration}")
    print(f"Animation Frames (1 frame every {SKIP_FRAMES} iterations): {len(df_filtered)}")
    
    return df_filtered, max_iteration

# --- Create 3D Visualization ---
def visualize_3d_animation():
    data = load_data(LOG_FILE)
    if data is None:
        return
        
    df_filtered, max_iteration = data
    
    # Create figure
    fig = plt.figure(figsize=(12, 10))
    ax = fig.add_subplot(111, projection='3d')
    
    # Create surface plot of Rosenbrock function
    x = np.linspace(-5, 5, 100)
    y = np.linspace(-5, 5, 100)
    X, Y = np.meshgrid(x, y)
    Z = rosenbrock_function(X, Y)
    Z_clipped = np.clip(Z, a_min=None, a_max=Z_MAX_CLIP)
    
    # Plot the surface
    ax.plot_surface(X, Y, Z_clipped, cmap='viridis', alpha=0.6, 
                   rstride=2, cstride=2, antialiased=True)
    
    # Initialize scatter plots for wolves (uniform black points)
    wolf_scatters = []
    for i in range(NUM_AGENTS):
        scatter = ax.plot([], [], [], 'o', color='k', markersize=6)[0]
        wolf_scatters.append(scatter)
    
    # Initialize trajectory lines (hidden by default)
    trajectory_lines = []
    for i in range(NUM_AGENTS):
        line = ax.plot([], [], [], '-', color='0.5', alpha=0.4, linewidth=1.0)[0]
        trajectory_lines.append(line)
    
    # Mark the global minimum (1, 1) with black star
    ax.plot([1], [1], [0], 'k*', markersize=12)
    
    # Set labels and title
    ax.set_xlabel('X Position')
    ax.set_ylabel('Y Position')
    ax.set_zlabel('Rosenbrock Value')
    ax.set_title('Grey Wolf Optimization on Rosenbrock Function')
    
    # Status text
    status_text = ax.text2D(0.02, 0.95, "", transform=ax.transAxes, fontsize=12)
    
    # Animation state and convergence precompute
    total_frames = len(df_filtered)
    state = {"index": 0, "playing": True, "show_traj": False}

    # Precompute convergence (use GlobalBest_Fitness when available)
    if 'GlobalBest_Fitness' in df_filtered.columns:
        conv_group = df_filtered.groupby('Iteration')['GlobalBest_Fitness'].min().reset_index()
        conv_col = 'GlobalBest_Fitness'
    else:
        conv_group = df_filtered.groupby('Iteration')['Fitness'].min().reset_index()
        conv_col = 'Fitness'
    conv_iters = conv_group['Iteration'].values
    conv_best = conv_group[conv_col].values

    # Convergence inset plot (top-right)
    ax_conv = fig.add_axes([0.70, 0.58, 0.25, 0.30])
    ax_conv.set_title('Convergence (Best Fitness)')
    ax_conv.set_xlabel('Iteration')
    ax_conv.set_ylabel('Best Fitness')
    ax_conv.grid(True, alpha=0.3)
    conv_line, = ax_conv.plot([], [], '-', color='k', linewidth=1.5)
    conv_point, = ax_conv.plot([], [], 'o', color='k', markersize=4)

    # Placeholders for widgets (assigned after creation)
    slider_ref = {"slider": None}

    def animate(frame):
        state["index"] = int(frame)
        current_iter = df_filtered['Iteration'].iloc[frame]
        current_data = df_filtered[df_filtered['Iteration'] == current_iter]
        
        # Update wolves' positions
        for i in range(NUM_AGENTS):
            wolf_data = current_data[current_data['Wolf'] == i+1]
            if not wolf_data.empty:
                x = wolf_data['Pos_X'].values[0]
                y = wolf_data['Pos_Y'].values[0]
                z = wolf_data['Fitness_Clipped'].values[0]
                
                wolf_scatters[i].set_data([x], [y])
                wolf_scatters[i].set_3d_properties([z])
                
                # Update trajectory
                if state["show_traj"]:
                    hist_data = df_filtered[(df_filtered['Wolf'] == i+1) & 
                                          (df_filtered['Iteration'] <= current_iter)]
                    trajectory_lines[i].set_data(hist_data['Pos_X'], hist_data['Pos_Y'])
                    trajectory_lines[i].set_3d_properties(hist_data['Fitness_Clipped'])
                else:
                    trajectory_lines[i].set_data([], [])
                    trajectory_lines[i].set_3d_properties([])
        
        # Update convergence inset
        upto = np.searchsorted(conv_iters, current_iter, side='right')
        conv_line.set_data(conv_iters[:upto], conv_best[:upto])
        if upto > 0:
            conv_point.set_data([conv_iters[upto-1]], [conv_best[upto-1]])
        else:
            conv_point.set_data([], [])

        # Update status
        best_fitness = current_data['Fitness'].min()
        status_text.set_text(f'Iteration: {current_iter}/{max_iteration}\nBest Fitness: {best_fitness:.6f}')
        
        # Sync slider if user isn't dragging
        if slider_ref["slider"] is not None:
            s = slider_ref["slider"]
            # Prevent recursive callbacks
            old = s.eventson
            s.eventson = False
            try:
                if s.val != frame:
                    s.set_val(frame)
            finally:
                s.eventson = old

        return wolf_scatters + trajectory_lines + [status_text, conv_line, conv_point]
    
    # Create animation
    anim = animation.FuncAnimation(
        fig, animate, frames=total_frames, 
        interval=100, blit=False, repeat=True
    )

    # Layout space for controls
    plt.subplots_adjust(bottom=0.22)

    # Slider for scrubbing frames
    ax_slider = plt.axes([0.15, 0.08, 0.7, 0.03])
    slider = Slider(ax_slider, 'Frame', 0, total_frames - 1, valinit=0, valstep=1)
    slider_ref["slider"] = slider

    def on_slider_change(val):
        frame = int(val)
        state["index"] = frame
        # Pause animation while scrubbing
        state["playing"] = False
        anim.event_source.stop()
        animate(frame)
        fig.canvas.draw_idle()

    slider.on_changed(on_slider_change)

    # Play/Pause button
    ax_play = plt.axes([0.15, 0.02, 0.1, 0.04])
    btn_play = Button(ax_play, 'Play/Pause')

    def on_play_clicked(event):
        state["playing"] = not state["playing"]
        if state["playing"]:
            anim.event_source.start()
        else:
            anim.event_source.stop()

    btn_play.on_clicked(on_play_clicked)

    # Reset button
    ax_reset = plt.axes([0.27, 0.02, 0.1, 0.04])
    btn_reset = Button(ax_reset, 'Reset')

    def on_reset_clicked(event):
        state["playing"] = False
        anim.event_source.stop()
        slider.set_val(0)
        animate(0)
        fig.canvas.draw_idle()

    btn_reset.on_clicked(on_reset_clicked)

    # Toggle trajectories
    ax_toggle = plt.axes([0.40, 0.015, 0.15, 0.08])
    chk = CheckButtons(ax_toggle, ["Show trajectories"], [False])

    def on_toggle(label):
        state["show_traj"] = not state["show_traj"]
        animate(state["index"])  # refresh
        fig.canvas.draw_idle()

    chk.on_clicked(on_toggle)
    
    plt.tight_layout()
    plt.show()
    
    return anim

# --- Alternative: Static 3D Plot ---
def create_static_3d_plot():
    """Create a static 3D plot showing final positions."""
    data = load_data(LOG_FILE)
    if data is None:
        return
        
    df_filtered, max_iteration = data
    
    fig = plt.figure(figsize=(12, 10))
    ax = fig.add_subplot(111, projection='3d')
    
    # Create surface
    x = np.linspace(-5, 5, 100)
    y = np.linspace(-5, 5, 100)
    X, Y = np.meshgrid(x, y)
    Z = rosenbrock_function(X, Y)
    Z_clipped = np.clip(Z, a_min=None, a_max=Z_MAX_CLIP)
    
    ax.plot_surface(X, Y, Z_clipped, cmap='viridis', alpha=0.6, 
                   rstride=2, cstride=2, antialiased=True)
    
    # Get final positions
    final_iteration = df_filtered['Iteration'].max()
    final_data = df_filtered[df_filtered['Iteration'] == final_iteration]
    
    colors = plt.cm.rainbow(np.linspace(0, 1, NUM_AGENTS))
    
    # Plot final positions
    for i in range(NUM_AGENTS):
        wolf_data = final_data[final_data['Wolf'] == i+1]
        if not wolf_data.empty:
            x = wolf_data['Pos_X'].values[0]
            y = wolf_data['Pos_Y'].values[0]
            z = wolf_data['Fitness_Clipped'].values[0]
            
            ax.plot([x], [y], [z], 'o', color=colors[i], 
                   markersize=10, label=f'Wolf {i+1}')
            
            # Plot trajectory
            hist_data = df_filtered[df_filtered['Wolf'] == i+1]
            ax.plot(hist_data['Pos_X'], hist_data['Pos_Y'], 
                   hist_data['Fitness_Clipped'], '-', 
                   color=colors[i], alpha=0.4, linewidth=1)
    
    # Mark important points
    ax.plot([1], [1], [0], 'r*', markersize=20, label='Global Minimum (1,1)')
    
    # Get alpha wolf position
    alpha_x = final_data['Alpha_X'].iloc[0]
    alpha_y = final_data['Alpha_Y'].iloc[0]
    alpha_z = rosenbrock_function(alpha_x, alpha_y)
    ax.plot([alpha_x], [alpha_y], [alpha_z], 'ks', markersize=10, 
           label=f'Alpha Wolf (fitness: {alpha_z:.6f})')
    
    ax.set_xlabel('X Position')
    ax.set_ylabel('Y Position')
    ax.set_zlabel('Rosenbrock Value')
    ax.set_title(f'GWO Final Positions (Iteration {final_iteration})')
    ax.legend()
    
    plt.tight_layout()
    plt.show()

if __name__ == "__main__":
    print("GWO 3D Visualization")
    print("1. Animated visualization")
    print("2. Static final positions")
    
    choice = input("Choose visualization type (1 or 2): ").strip()
    
    if choice == "1":
        print("Creating animated visualization...")
        anim = visualize_3d_animation()
    else:
        print("Creating static visualization...")
        create_static_3d_plot()