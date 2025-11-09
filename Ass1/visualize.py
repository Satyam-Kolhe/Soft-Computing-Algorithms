import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import os

# --- Configuration ---
LOG_FILE = "fuzzy_rating_data_4ops.csv"
PLT_WIDTH = 0.25 # Bar width

# --- Membership Function Definitions ---

def trapezoidal_membership(x, a, b, c, d):
    """Calculates membership using a trapezoidal function."""
    return np.maximum(0, np.minimum(1, np.minimum(
        np.divide((x - a), (b - a), out=np.zeros_like(x), where=(b!=a)), 
        np.divide((d - x), (d - c), out=np.zeros_like(x), where=(d!=c))
    )))

# --- Data Loading ---

def load_csv_data(filename=LOG_FILE):
    """
    Load fuzzy rating data from CSV file or create sample data if missing.
    """
    if os.path.exists(filename):
        try:
            df = pd.read_csv(filename)
            print(f"Successfully loaded {len(df)} customer ratings from {filename}")
            return df
        except Exception as e:
            print(f"Error reading {filename}: {e}")

    print(f"Warning: {filename} not found. Using built-in sample data.")
    data = {
        'Name': ['Amy', 'Ben', 'Celia', 'David'],
        'GreatRating': [0.8, 0.2, 0.5, 0.9],
        'PoorRating': [0.1, 0.7, 0.5, 0.05],
        'Union': [0.8, 0.7, 0.5, 0.9],
        'Intersection': [0.1, 0.2, 0.5, 0.05],
        'Complement': [0.2, 0.8, 0.5, 0.1],
        'BoundedSum': [0.9, 0.9, 1.0, 0.95],
        'Decision': ['Excellent', 'Poor', 'Mixed', 'Excellent']
    }
    return pd.DataFrame(data)

# --- Visualization ---

def plot_fuzzy_customer_ratings():
    """
    Visualize fuzzy set operations for customer rating analysis.
    """
    df = load_csv_data()
    
    # Create 3x2 figure with 6 distinct plots
    fig, axes = plt.subplots(3, 2, figsize=(16, 12))
    fig.suptitle('Fuzzy Set Operations on Customer Ratings (4 Key Operators)', 
                 fontsize=16, fontweight='bold')
    
    # Define universe of discourse (crisp score from 0 to 10)
    crisp_score = np.linspace(0, 10, 1000)
    
    # --- Data Extraction for Plots ---
    names = df['Name'].tolist()
    great_vals = df['GreatRating'].tolist()
    poor_vals = df['PoorRating'].tolist()
    union_vals = df['Union'].tolist()
    intersection_vals = df['Intersection'].tolist()
    complement_vals = df['Complement'].tolist()
    bounded_sum_vals = df['BoundedSum'].tolist()
    
    x_pos = np.arange(len(names))
    x_ticks = np.arange(len(names))

    # --------------------------------------------------------------------------------
    # ROW 1: MEMBERSHIP FUNCTIONS
    # --------------------------------------------------------------------------------

    # 1. Great Rating MF (ax00)
    great_rating_func = trapezoidal_membership(crisp_score, 4.0, 7.0, 10, 10.001) 
    axes[0, 0].plot(crisp_score, great_rating_func, 'b-', linewidth=3, label=r'Great ($\mu_G$)')
    axes[0, 0].fill_between(crisp_score, great_rating_func, alpha=0.3, color='blue')
    axes[0, 0].set_title('1. Fuzzy Set: "Great Rating"')
    axes[0, 0].set_ylabel('Membership Degree (0-1)')
    axes[0, 0].set_xlim(0, 10); axes[0, 0].set_ylim(0, 1.1); axes[0, 0].grid(True, alpha=0.3)
    axes[0, 0].legend()
    
    # 2. Poor Rating MF (ax01)
    poor_rating_func = trapezoidal_membership(crisp_score, 0, 0.001, 3.0, 6.0) 
    axes[0, 1].plot(crisp_score, poor_rating_func, 'r-', linewidth=3, label=r'Poor ($\mu_P$)')
    axes[0, 1].fill_between(crisp_score, poor_rating_func, alpha=0.3, color='red')
    axes[0, 1].set_title('2. Fuzzy Set: "Poor Rating"')
    axes[0, 1].set_ylabel('Membership Degree (0-1)')
    axes[0, 1].set_xlim(0, 10); axes[0, 1].set_ylim(0, 1.1); axes[0, 1].grid(True, alpha=0.3)
    axes[0, 1].legend()

    # --------------------------------------------------------------------------------
    # ROW 2: T-CONORMS (UNION & BOUNDED SUM)
    # --------------------------------------------------------------------------------

    # 3. Fuzzy Union (Max) (ax10)
    axes[1, 0].bar(x_pos, union_vals, PLT_WIDTH * 2, label=r'Union ($G \cup P$)', alpha=0.8, color='orange')
    axes[1, 0].set_title('3. Fuzzy Union: Basic Sentiment (Max/OR)')
    axes[1, 0].set_ylabel('Membership Degree')
    axes[1, 0].set_xticks(x_ticks); axes[1, 0].set_xticklabels(names); axes[1, 0].set_ylim(0, 1.1)
    axes[1, 0].grid(True, alpha=0.3, axis='y'); axes[1, 0].legend()
    
    # 4. Fuzzy Bounded Sum (ax11)
    axes[1, 1].bar(x_pos, bounded_sum_vals, PLT_WIDTH * 2, label=r'Bounded Sum ($G + P$)', alpha=0.8, color='purple')
    axes[1, 1].set_title('4. Fuzzy Bounded Sum: Alternative OR')
    axes[1, 1].set_ylabel('Membership Degree')
    axes[1, 1].set_xticks(x_ticks); axes[1, 1].set_xticklabels(names); axes[1, 1].set_ylim(0, 1.1)
    axes[1, 1].grid(True, alpha=0.3, axis='y'); axes[1, 1].legend()

    # --------------------------------------------------------------------------------
    # ROW 3: LINE GRAPH COMPARISON & COMPLEMENT
    # --------------------------------------------------------------------------------
    
    # 5. Line Graph: Union vs Intersection (ax20)
    axes[2, 0].plot(x_pos, union_vals, marker='o', linestyle='-', color='orange', linewidth=2, label=r'Union ($G \cup P$)')
    axes[2, 0].plot(x_pos, intersection_vals, marker='s', linestyle='--', color='green', linewidth=2, label=r'Intersection ($G \cap P$)')

    axes[2, 0].set_title('5. Comparison: Union (OR) vs Intersection (AND)')
    axes[2, 0].set_xlabel('Customers')
    axes[2, 0].set_ylabel('Membership Degree')
    axes[2, 0].set_xticks(x_ticks); axes[2, 0].set_xticklabels(names); axes[2, 0].set_ylim(0, 1.1)
    axes[2, 0].grid(True, alpha=0.5); axes[2, 0].legend()
    
    # 6. Fuzzy Complement and Decision (ax21)
    decision_colors = [('green' if d == 'Excellent' else ('orange' if d == 'Mixed' else 'red')) for d in df['Decision'].tolist()]
    
    axes[2, 1].bar(x_pos - PLT_WIDTH / 2, great_vals, PLT_WIDTH, label=r'Great ($\mu_G$)', alpha=0.7, color='blue')
    bars = axes[2, 1].bar(x_pos + PLT_WIDTH / 2, complement_vals, PLT_WIDTH, label=r'NOT Great ($\neg G$)', alpha=0.8, color='cyan')
    
    axes[2, 1].set_title('6. Fuzzy Complement ($\neg G$) and Decision')
    axes[2, 1].set_xlabel('Customers')
    axes[2, 1].set_ylabel('Membership Degree')
    axes[2, 1].set_xticks(x_ticks); axes[2, 1].set_xticklabels(names, rotation=45, ha='right'); axes[2, 1].set_ylim(0, 1.1)
    axes[2, 1].grid(True, alpha=0.3, axis='y'); axes[2, 1].legend()
    
    # Add decision labels for clarity
    for i, decision in enumerate(df['Decision'].tolist()):
        axes[2, 1].text(x_pos[i] + PLT_WIDTH / 2, complement_vals[i] + 0.05,
                        decision, ha='center', va='bottom', fontweight='bold', 
                        fontsize=9, color='black',
                        bbox=dict(facecolor=decision_colors[i], alpha=0.3, boxstyle='round,pad=0.2'))

    plt.tight_layout()
    plt.show()

if __name__ == "__main__":
    plot_fuzzy_customer_ratings()
