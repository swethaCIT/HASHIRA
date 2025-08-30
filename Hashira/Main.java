import java.util.*;
import java.util.regex.*;

public class Main {
    
    public static void main(String[] args) {
        String jsonInput = """
        {
            "keys": {
                "n": 4,
                "k": 3
            },
            "1": {
                "base": "10",
                "value": "4"
            },
            "2": {
                "base": "2",
                "value": "111"
            },
            "3": {
                "base": "10",
                "value": "12"
            },
            "6": {
                "base": "4",
                "value": "213"
            }
        }
        """;
        
        try {
            solve(jsonInput);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public static void solve(String jsonInput) throws Exception {
        // Parse keys
        int n = extractInt(jsonInput, "\"n\"\\s*:\\s*(\\d+)");
        int k = extractInt(jsonInput, "\"k\"\\s*:\\s*(\\d+)");
        
        System.out.println("n = " + n + ", k = " + k);
        
        // Parse points
        List<Point> points = new ArrayList<>();
        
        // Find all numbered sections (roots)
        Pattern rootPattern = Pattern.compile("\"(\\d+)\"\\s*:\\s*\\{[^}]+\\}");
        Matcher rootMatcher = rootPattern.matcher(jsonInput);
        
        while (rootMatcher.find()) {
            String rootSection = rootMatcher.group(0);
            int x = Integer.parseInt(rootMatcher.group(1));
            
            // Extract base and value from this root section
            int base = extractInt(rootSection, "\"base\"\\s*:\\s*\"(\\d+)\"");
            String value = extractString(rootSection, "\"value\"\\s*:\\s*\"([^\"]+)\"");
            
            // Convert value from given base to decimal
            long y = convertToDecimal(value, base);
            points.add(new Point(x, y));
            
            System.out.println("Point: (" + x + ", " + y + ") [base " + base + " value: " + value + "]");
        }
        
        // Sort points by x coordinate
        points.sort(Comparator.comparingInt(p -> p.x));
        
        // Use first k points for interpolation
        List<Point> selectedPoints = points.subList(0, k);
        System.out.println("Using " + k + " points for interpolation:");
        for (Point p : selectedPoints) {
            System.out.println("  (" + p.x + ", " + p.y + ")");
        }
        
        // Find polynomial coefficients using Lagrange interpolation
        double[] coefficients = lagrangeInterpolation(selectedPoints);
        
        System.out.println("\nPolynomial coefficients:");
        for (int i = 0; i < coefficients.length; i++) {
            System.out.printf("a%d = %.6f\n", i, coefficients[i]);
        }
        
        // The constant term (secret) is the coefficient of x^0
        System.out.printf("\nSecret (constant term): %.0f\n", coefficients[0]);
        
        // Verify with all points
        System.out.println("\nVerification:");
        for (Point p : points) {
            double calculated = evaluatePolynomial(coefficients, p.x);
            System.out.printf("f(%d) = %.2f, expected: %d, match: %s\n", 
                p.x, calculated, p.y, Math.abs(calculated - p.y) < 0.001 ? "✓" : "✗");
        }
    }
    
    // Helper method to extract integer from JSON string using regex
    private static int extractInt(String json, String pattern) {
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(json);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        throw new RuntimeException("Could not find pattern: " + pattern);
    }
    
    // Helper method to extract string from JSON using regex
    private static String extractString(String json, String pattern) {
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1);
        }
        throw new RuntimeException("Could not find pattern: " + pattern);
    }
    
    // Convert number from given base to decimal
    public static long convertToDecimal(String value, int base) {
        long result = 0;
        long power = 1;
        
        for (int i = value.length() - 1; i >= 0; i--) {
            char digit = value.charAt(i);
            int digitValue;
            
            if (Character.isDigit(digit)) {
                digitValue = digit - '0';
            } else {
                digitValue = Character.toUpperCase(digit) - 'A' + 10;
            }
            
            if (digitValue >= base) {
                throw new IllegalArgumentException("Invalid digit " + digit + " for base " + base);
            }
            
            result += digitValue * power;
            power *= base;
        }
        
        return result;
    }
    
    // Lagrange interpolation to find polynomial coefficients
    public static double[] lagrangeInterpolation(List<Point> points) {
        int n = points.size();
        double[] coefficients = new double[n];
        
        for (int i = 0; i < n; i++) {
            Point pi = points.get(i);
            double[] lagrangePoly = getLagrangePolynomial(points, i);
            
            // Add yi * Li(x) to the result polynomial
            for (int j = 0; j < n; j++) {
                coefficients[j] += pi.y * lagrangePoly[j];
            }
        }
        
        return coefficients;
    }
    
    // Get Lagrange basis polynomial Li(x) coefficients
    public static double[] getLagrangePolynomial(List<Point> points, int i) {
        int n = points.size();
        double[] poly = {1.0}; // Start with polynomial "1"
        
        Point pi = points.get(i);
        
        for (int j = 0; j < n; j++) {
            if (i != j) {
                Point pj = points.get(j);
                double denominator = pi.x - pj.x;
                
                // Multiply by (x - xj) / (xi - xj)
                poly = multiplyByLinear(poly, -pj.x / denominator, 1.0 / denominator);
            }
        }
        
        return poly;
    }
    
    // Multiply polynomial by (ax + b)
    public static double[] multiplyByLinear(double[] poly, double a, double b) {
        double[] result = new double[poly.length + 1];
        
        // Multiply by x term (coefficient b)
        for (int i = 0; i < poly.length; i++) {
            result[i + 1] += poly[i] * b;
        }
        
        // Multiply by constant term (coefficient a)
        for (int i = 0; i < poly.length; i++) {
            result[i] += poly[i] * a;
        }
        
        return result;
    }
    
    // Evaluate polynomial at given x
    public static double evaluatePolynomial(double[] coefficients, double x) {
        double result = 0;
        double power = 1;
        
        for (double coeff : coefficients) {
            result += coeff * power;
            power *= x;
        }
        
        return result;
    }
    
    // Helper class for points
    static class Point {
        int x;
        long y;
        
        Point(int x, long y) {
            this.x = x;
            this.y = y;
        }
    }
}