import numpy as np
import matplotlib.pyplot as plt
from typing import Tuple, Callable
import sys

class FuzzyMembershipPlotter:
    """A comprehensive fuzzy membership function plotter with interactive terminal interface."""
    
    def __init__(self):
        self.x_range = np.linspace(-10, 10, 1000)
        self.functions = {
            1: ("Triangular", self.triangular, ["a (left base)", "b (peak)", "c (right base)"]),
            2: ("Trapezoidal", self.trapezoidal, ["a (left base)", "b (left top)", "c (right top)", "d (right base)"]),
            3: ("Gaussian", self.gaussian, ["mean (μ)", "sigma (σ)"]),
            4: ("Generalized Gaussian", self.generalized_gaussian, ["mean (μ)", "sigma (σ)", "beta (shape)"]),
            5: ("Sigmoidal", self.sigmoidal, ["a (slope)", "c (center)"]),
            6: ("Difference of Sigmoids", self.difference_sigmoids, ["a1 (slope 1)", "c1 (center 1)", "a2 (slope 2)", "c2 (center 2)"]),
            7: ("Product of Sigmoids", self.product_sigmoids, ["a1 (slope 1)", "c1 (center 1)", "a2 (slope 2)", "c2 (center 2)"]),
            8: ("Generalized Bell", self.generalized_bell, ["a (width)", "b (slope)", "c (center)"]),
            9: ("S-shaped (Sigmoid)", self.s_shaped, ["a (foot)", "b (shoulder)"]),
            10: ("Z-shaped (Reverse Sigmoid)", self.z_shaped, ["a (shoulder)", "b (foot)"])
        }
    
    def triangular(self, x: np.ndarray, params: list) -> np.ndarray:
        """Triangular membership function: max(min((x-a)/(b-a), (c-x)/(c-b)), 0)"""
        a, b, c = params
        if a >= b or b >= c:
            raise ValueError("Parameters must satisfy: a < b < c")
        
        y = np.maximum(
            np.minimum((x - a) / (b - a), (c - x) / (c - b)), 
            0
        )
        return y
    
    def trapezoidal(self, x: np.ndarray, params: list) -> np.ndarray:
        """Trapezoidal membership function"""
        a, b, c, d = params
        if a >= b or b >= c or c >= d:
            raise ValueError("Parameters must satisfy: a < b ≤ c < d")
        
        y = np.maximum(
            np.minimum(
                np.minimum((x - a) / (b - a), 1),
                (d - x) / (d - c)
            ), 
            0
        )
        return y
    
    def gaussian(self, x: np.ndarray, params: list) -> np.ndarray:
        """Gaussian membership function: exp(-0.5 * ((x-μ)/σ)²)"""
        mean, sigma = params
        if sigma <= 0:
            raise ValueError("Sigma must be positive")
        
        return np.exp(-0.5 * ((x - mean) / sigma) ** 2)
    
    def generalized_gaussian(self, x: np.ndarray, params: list) -> np.ndarray:
        """Generalized Gaussian membership function: exp(-0.5 * |((x-μ)/σ)|^(2*β))"""
        mean, sigma, beta = params
        if sigma <= 0 or beta <= 0:
            raise ValueError("Sigma and beta must be positive")
        
        return np.exp(-0.5 * np.abs((x - mean) / sigma) ** (2 * beta))
    
    def sigmoidal(self, x: np.ndarray, params: list) -> np.ndarray:
        """Sigmoidal membership function: 1 / (1 + exp(-a*(x-c)))"""
        a, c = params
        if a == 0:
            raise ValueError("Slope parameter 'a' cannot be zero")
        
        return 1 / (1 + np.exp(-a * (x - c)))
    
    def difference_sigmoids(self, x: np.ndarray, params: list) -> np.ndarray:
        """Difference of two sigmoids"""
        a1, c1, a2, c2 = params
        if a1 == 0 or a2 == 0:
            raise ValueError("Slope parameters cannot be zero")
        
        sig1 = 1 / (1 + np.exp(-a1 * (x - c1)))
        sig2 = 1 / (1 + np.exp(-a2 * (x - c2)))
        return sig1 - sig2
    
    def product_sigmoids(self, x: np.ndarray, params: list) -> np.ndarray:
        """Product of two sigmoids"""
        a1, c1, a2, c2 = params
        if a1 == 0 or a2 == 0:
            raise ValueError("Slope parameters cannot be zero")
        
        sig1 = 1 / (1 + np.exp(-a1 * (x - c1)))
        sig2 = 1 / (1 + np.exp(-a2 * (x - c2)))
        return sig1 * sig2
    
    def generalized_bell(self, x: np.ndarray, params: list) -> np.ndarray:
        """Generalized Bell membership function: 1 / (1 + |((x-c)/a)|^(2*b))"""
        a, b, c = params
        if a <= 0 or b <= 0:
            raise ValueError("Parameters 'a' and 'b' must be positive")
        
        return 1 / (1 + np.abs((x - c) / a) ** (2 * b))
    
    def s_shaped(self, x: np.ndarray, params: list) -> np.ndarray:
        """S-shaped membership function"""
        a, b = params
        if a >= b:
            raise ValueError("Parameter 'a' must be less than 'b'")
        
        y = np.zeros_like(x)
        
        # Three regions
        mask1 = x <= a
        mask2 = (x > a) & (x <= (a + b) / 2)
        mask3 = (x > (a + b) / 2) & (x < b)
        mask4 = x >= b
        
        y[mask1] = 0
        y[mask2] = 2 * ((x[mask2] - a) / (b - a)) ** 2
        y[mask3] = 1 - 2 * ((x[mask3] - b) / (b - a)) ** 2
        y[mask4] = 1
        
        return y
    
    def z_shaped(self, x: np.ndarray, params: list) -> np.ndarray:
        """Z-shaped membership function (reverse of S-shaped)"""
        a, b = params
        if a >= b:
            raise ValueError("Parameter 'a' must be less than 'b'")
        
        return 1 - self.s_shaped(x, [a, b])
    
    def get_user_input(self, param_name: str, param_type=float):
        """Get validated user input for parameters"""
        while True:
            try:
                value = param_type(input(f"Enter {param_name}: "))
                return value
            except ValueError:
                print(f"Invalid input. Please enter a valid {param_type.__name__}.")
            except KeyboardInterrupt:
                print("\nExiting...")
                sys.exit(0)
    
    def display_menu(self):
        """Display the main menu of membership functions"""
        print("\n" + "="*60)
        print("FUZZY MEMBERSHIP FUNCTION PLOTTER")
        print("="*60)
        print("Available Membership Functions:")
        print("-" * 40)
        
        for key, (name, _, params) in self.functions.items():
            print(f"{key:2d}. {name}")
        
        print(" 0. Exit")
        print("-" * 40)
    
    def get_parameters(self, param_names: list) -> list:
        """Get parameters from user input"""
        params = []
        print(f"\nEnter parameters:")
        
        for param_name in param_names:
            param_value = self.get_user_input(param_name)
            params.append(param_value)
        
        return params
    
    def plot_function(self, func_name: str, func: Callable, params: list):
        """Plot the membership function"""
        try:
            y = func(self.x_range, params)
            
            plt.figure(figsize=(10, 6))
            plt.plot(self.x_range, y, 'b-', linewidth=2, label=f'{func_name}')
            plt.grid(True, alpha=0.3)
            plt.xlabel('x', fontsize=12)
            plt.ylabel('Membership Degree μ(x)', fontsize=12)
            plt.title(f'{func_name} Membership Function', fontsize=14, fontweight='bold')
            plt.ylim(-0.1, 1.1)
            plt.legend()
            
            # Add parameter information to the plot
            param_str = ', '.join([f'{p:.2f}' for p in params])
            plt.text(0.02, 0.95, f'Parameters: [{param_str}]', 
                    transform=plt.gca().transAxes, 
                    bbox=dict(boxstyle='round', facecolor='white', alpha=0.8),
                    fontsize=10, verticalalignment='top')
            
            plt.tight_layout()
            plt.show()
            
        except ValueError as e:
            print(f"Error: {e}")
        except Exception as e:
            print(f"An unexpected error occurred: {e}")
    
    def run(self):
        """Main program loop"""
        print("Welcome to the Fuzzy Membership Function Plotter!")
        print("This program allows you to visualize various fuzzy membership functions.")
        
        while True:
            try:
                self.display_menu()
                
                choice = self.get_user_input("Enter your choice (0-10)", int)
                
                if choice == 0:
                    print("Thank you for using the Fuzzy Membership Function Plotter!")
                    break
                
                if choice not in self.functions:
                    print("Invalid choice. Please select a number between 0-10.")
                    continue
                
                func_name, func, param_names = self.functions[choice]
                
                print(f"\nSelected: {func_name}")
                print(f"This function requires {len(param_names)} parameters.")
                
                while True:
                    try:
                        params = self.get_parameters(param_names)
                        self.plot_function(func_name, func, params)
                        
                        # Ask if user wants to try different parameters
                        while True:
                            retry = input(f"\nTry different parameters for {func_name}? (y/n): ").lower().strip()
                            if retry in ['y', 'yes']:
                                break
                            elif retry in ['n', 'no']:
                                break
                            else:
                                print("Please enter 'y' or 'n'.")
                        
                        if retry in ['n', 'no']:
                            break
                            
                    except KeyboardInterrupt:
                        print("\nReturning to main menu...")
                        break
                    except Exception as e:
                        print(f"An error occurred: {e}")
                        break
                        
            except KeyboardInterrupt:
                print("\nExiting...")
                break
            except Exception as e:
                print(f"An unexpected error occurred: {e}")

def main():
    """Entry point of the program"""
    try:
        plotter = FuzzyMembershipPlotter()
        plotter.run()
    except Exception as e:
        print(f"Failed to start the program: {e}")

if __name__ == "__main__":
    main()