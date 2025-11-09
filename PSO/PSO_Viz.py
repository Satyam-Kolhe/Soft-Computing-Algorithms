import pandas as pd
import matplotlib.pyplot as plt
import matplotlib.animation as animation
import numpy as np
import os

LOG_FILE = "pso_particle_log_rosenbrock.txt"
NUM_PARTICLES = 8 
# Max iterations is 506
SKIP_FRAMES = 5 # Plot every 5th frame to speed up the animation

def load_data(filename):
    """
    Reads the PSO log file and preprocesses the data for animation.
    """
    if not os.path.exists(filename):
        print(f"Error: Log file '{filename}' not found.")
        print("Please ensure PSOMain.java was compiled and run successfully to generate the data.")
        return None
    
    df = pd.read_csv(filename)
    
    # Calculate initial bounds for plotting the static background
    min_x, max_x = df['Pos_X'].min(), df['Pos_X'].max()
    min_y, max_y = df['Pos_Y'].min(), df['Pos_Y'].max()
    
    # Filter the data to use only every SKIP_FRAMES iteration
    df_filtered = df[df['Iteration'] % SKIP_FRAMES == 0].reset_index(drop=True)
    
    max_iteration = df['Iteration'].max()
    
    print(f"\n--- Animation Setup ---")
    print(f"Total Iterations in Log: {max_iteration}")
    print(f"Animation Frames (1 frame every {SKIP_FRAMES} iterations): {len(df_filtered)}")

    return df_filtered, max_iteration, (min_x, max_x, min_y, max_y)


# --- Animation Function ---

def animate_pso(i, df, lines, scatters, gbest_scatter, gbest_pos_text, current_iteration_text):
    """
    Update function for the animation. Called once per frame.
    i is the index into the filtered DataFrame.
    """
    
    # Get the data slice corresponding to the current frame index i
    current_data_row = df.iloc[i]
    current_iteration = current_data_row['Iteration']

    # Update particle positions and trajectories
    for idx in range(1, NUM_PARTICLES + 1):
        # Filter the current state for particle idx
        p_data = df[df['Iteration'] == current_iteration]
        p_data_current = p_data[p_data['Particle'] == idx]
        
        if not p_data_current.empty:
            x_pos = p_data_current['Pos_X'].iloc[0]
            y_pos = p_data_current['Pos_Y'].iloc[0]
            
            # 1. Update position scatter (Particle Head)
            scatters[idx].set_offsets([[x_pos, y_pos]])

            # 2. Update trajectory line (Particle History up to this point)
            # Find all positions for this particle up to the current iteration
            particle_history = df[(df['Particle'] == idx) & (df['Iteration'] <= current_iteration)]
            x_hist = particle_history['Pos_X']
            y_hist = particle_history['Pos_Y']
            lines[idx].set_data(x_hist, y_hist)
            
    # Update GBest position
    gbest_x = current_data_row['GBest_X']
    gbest_y = current_data_row['GBest_Y']
    gbest_fitness = current_data_row['Fitness']
    
    gbest_scatter.set_offsets([[gbest_x, gbest_y]])
    
    # Update text labels
    current_iteration_text.set_text(f'Iteration: {current_iteration}/{df["Iteration"].max()}')
    gbest_pos_text.set_text(f'GBest: ({gbest_x:.3f}, {gbest_y:.3f})\nFitness: {gbest_fitness:.5f}')

    # CRITICAL FIX: Return a flat list of all artists
    all_artists = list(lines.values()) + list(scatters.values()) + [gbest_scatter, gbest_pos_text, current_iteration_text]
    return all_artists


# --- Main Plotting Function ---

def visualize_pso_animation():
    
    # 1. Load and prepare data
    data = load_data(LOG_FILE)
    if data is None:
        return
        
    df_filtered, max_iteration, (min_x, max_x, min_y, max_y) = data
    
    num_frames = len(df_filtered)

    # 2. Setup Plot
    fig, ax = plt.subplots(figsize=(10, 10))
    colors = ['#1f77b4', '#ff7f0e', '#2ca02c', '#d62728', '#9467bd', '#8c564b', '#e377c2', '#7f7f7f']
    
    # Define initial plot limits 
    padding = 0.5
    ax.set_xlim(min_x - padding, max_x + padding)
    ax.set_ylim(min_y - padding, max_y + padding)
    ax.set_title("PSO Convergence to Rosenbrock Minimum", fontsize=16)
    ax.set_xlabel("X Position", fontsize=12)
    ax.set_ylabel("Y Position", fontsize=12)
    ax.grid(True, linestyle='--', alpha=0.5)

    # 3. Initialize dynamic elements (lines, scatters, text)
    lines = {}
    scatters = {}
    
    # Initial data state (first frame)
    initial_data_row = df_filtered.iloc[0]
    initial_gbest_x = initial_data_row['GBest_X']
    initial_gbest_y = initial_data_row['GBest_Y']
    initial_gbest_fitness = initial_data_row['Fitness']

    for idx in range(1, NUM_PARTICLES + 1):
        color = colors[(idx - 1) % len(colors)]
        
        # Particle Trajectory Line (starts empty, is populated in animate_pso)
        line, = ax.plot([], [], color=color, linestyle='-', linewidth=1.5, alpha=0.5, label=f'P{idx} Trajectory')
        lines[idx] = line

        # Particle Head Scatter (shows current position)
        p_data = df_filtered[df_filtered['Iteration'] == initial_data_row['Iteration']]
        p_data_current = p_data[p_data['Particle'] == idx]

        if not p_data_current.empty:
            x_pos = p_data_current['Pos_X'].iloc[0]
            y_pos = p_data_current['Pos_Y'].iloc[0]
            scatter = ax.scatter([x_pos], [y_pos], color=color, s=100, marker='o', edgecolors='black', zorder=5, label=f'P{idx} Head')
            scatters[idx] = scatter

    # Global Best Marker (The Red Star)
    gbest_scatter = ax.scatter([initial_gbest_x], [initial_gbest_y], 
                               color='red', s=400, marker='*', edgecolors='black', 
                               linewidth=1.5, zorder=6, label='Global Best')

    # Status Text (outside the plot area)
    current_iteration_text = ax.text(0.01, 0.99, f'Iteration: {initial_data_row["Iteration"]}/{max_iteration}', 
                                     transform=ax.transAxes, fontsize=14, va='top', fontweight='bold')
                                     
    gbest_pos_text = ax.text(1.05, 0.95, 
                             f'GBest: ({initial_gbest_x:.3f}, {initial_gbest_y:.3f})\nFitness: {initial_gbest_fitness:.5f}', 
                             transform=ax.transAxes, fontsize=12, va='top', 
                             bbox=dict(boxstyle="round", alpha=0.1, color="red"))

    # 4. Create the Animation
    anim = animation.FuncAnimation(
        fig, 
        animate_pso, 
        frames=range(num_frames), 
        fargs=(df_filtered, lines, scatters, gbest_scatter, gbest_pos_text, current_iteration_text),
        interval=50,  # Milliseconds between frames (20 fps)
        blit=False, 
        repeat=False
    )
    
    # Final cleanup and display
    ax.legend(loc='best', bbox_to_anchor=(1.05, 0.6), fontsize=9, title="Status")
    plt.tight_layout(rect=[0, 0, 1, 1]) # Adjust layout for text outside plot
    plt.show()

if __name__ == "__main__":
    visualize_pso_animation()
