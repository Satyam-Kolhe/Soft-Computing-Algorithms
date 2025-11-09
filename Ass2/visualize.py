import pandas as pd
import numpy as np
import matplotlib.pyplot as plt
import seaborn as sns
import io
import os

# --- Configuration ---
CSV_FILE_NAME = "fuzzy_project_risk.csv"

def read_fuzzy_data(filename):
    """
    Reads fuzzy relation data from the specific multi-section CSV format 
    exported by the Java program.
    """
    relations = {}
    current_relation = None
    
    try:
        with open(filename, 'r') as file:
            lines = file.readlines()
            
        i = 0
        while i < len(lines):
            line = lines[i].strip()
            
            if not line:
                i += 1
                continue
            
            # Check for a new section header (e.g., 'Role_to_Tool')
            if line and not line.startswith(',') and ',' not in line:
                current_relation = line
                i += 1
                
                # The next line is the header row
                header_line = lines[i].strip()
                data_lines = [header_line]
                i += 1
                
                # Collect subsequent data rows for this section
                while i < len(lines) and lines[i].strip() and not lines[i].strip().startswith('Role') and not lines[i].strip().startswith('Tool'):
                    data_lines.append(lines[i].strip())
                    i += 1
                
                if len(data_lines) > 1:
                    df = pd.read_csv(io.StringIO('\n'.join(data_lines)), index_col=0)
                    relations[current_relation] = df
                
            else:
                i += 1 # Skip unexpected lines
                
        return relations
    
    except Exception as e:
        print(f"\n[ERROR] Could not read fuzzy relations from '{filename}'.")
        print(f"Details: {e}")
        print("Please ensure the Java program has run successfully.")
        return None

def visualize_fuzzy_relations(relations):
    """Generates heatmaps for all loaded fuzzy relations."""
    
    # 1. Prepare dataframes for plotting
    R1 = relations.get('Role_to_Tool')
    R2 = relations.get('Tool_to_Success')
    R3_MM = relations.get('Role_to_Success_MaxMin')
    R3_MP = relations.get('Role_to_Success_MaxProduct')
    
    # FIX: Explicitly check if any required DataFrame is None or empty.
    required_dfs = [R1, R2, R3_MM, R3_MP]
    if any(df is None or df.empty for df in required_dfs):
        print("[ERROR] Missing or empty required relations in data. Cannot visualize.")
        return

    # 2. Setup Figure (2x2 grid)
    fig, axes = plt.subplots(2, 2, figsize=(14, 12))
    plt.suptitle("Fuzzy Relational Composition for Project Risk Assessment", fontsize=18, fontweight='bold')
    
    # --- Plotting function (Heatmap) ---
    def plot_heatmap(data, ax, title, cbar_ax=None):
        sns.heatmap(data.astype(float), annot=True, fmt=".2f", cmap="viridis", 
                    cbar_kws={'label': 'Membership Degree'},
                    linewidths=.5, linecolor='lightgray', ax=ax, vmin=0, vmax=1)
        ax.set_title(title, fontsize=14)
        ax.tick_params(axis='both', which='major', labelsize=10)

    # --- A. R1: Role -> Tool (Input) ---
    plot_heatmap(R1, axes[0, 0], "A. Input R1: Role -> Tool Proficiency")
    axes[0, 0].set_ylabel("Team Role", fontsize=12)
    axes[0, 0].set_xlabel("Tool", fontsize=12)

    # --- B. R2: Tool -> Success (Input) ---
    plot_heatmap(R2, axes[0, 1], "B. Input R2: Tool -> Success Impact (Fixed)")
    axes[0, 1].set_ylabel("Tool", fontsize=12)
    axes[0, 1].set_xlabel("Success Factor", fontsize=12)
    
    # --- C. R3: Max-Min Composition (Output) ---
    plot_heatmap(R3_MM, axes[1, 0], "C. R3 (Output): Role -> Success (MAX-MIN)")
    axes[1, 0].set_ylabel("Team Role", fontsize=12)
    axes[1, 0].set_xlabel("Success Factor", fontsize=12)
    
    # --- D. R3: Max-Product Composition (Output) ---
    plot_heatmap(R3_MP, axes[1, 1], "D. R3 (Output): Role -> Success (MAX-PRODUCT)")
    axes[1, 1].set_ylabel("Team Role", fontsize=12)
    axes[1, 1].set_xlabel("Success Factor", fontsize=12)
    
    plt.tight_layout(rect=[0, 0.03, 1, 0.96])
    plt.show()

if __name__ == "__main__":
    relations_data = read_fuzzy_data(CSV_FILE_NAME)
    if relations_data is not None:
        visualize_fuzzy_relations(relations_data)
    else:
        print("\nCould not generate visualization. Please run the Java program first.")
