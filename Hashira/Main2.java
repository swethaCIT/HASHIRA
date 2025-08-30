import java.math.BigInteger;
import java.util.*;
import java.util.regex.*;

public class Main2 {
    
    public static void main(String[] args) {
        String jsonInput = """
        {
            "keys": {
                "n": 10,
                "k": 7
            },
            "1": {
                "base": "6",
                "value": "13444211440455345511"
            },
            "2": {
                "base": "15",
                "value": "aed7015a346d635"
            },
            "3": {
                "base": "15",
                "value": "6aeeb69631c227c"
            },
            "4": {
                "base": "16",
                "value": "e1b5e05623d881f"
            },
            "5": {
                "base": "8",
                "value": "316034514573652620673"
            },
            "6": {
                "base": "3",
                "value": "2122212201122002221120200210011020220200"
            },
            "7": {
                "base": "3",
                "value": "20120221122211000100210021102001201112121"
            },
            "8": {
                "base": "6",
                "value": "20220554335330240002224253"
            },
            "9": {
                "base": "12",
                "value": "45153788322a1255483"
            },
            "10": {
                "base": "7",
                "value": "1101613130313526312514143"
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
            BigInteger y = convertToDecimal(value, base);
            points.add(new Point(x, y));
            
            System.out.println("Point: (" + x + ", " + y + ") [base " + base + " value: " + value + "]");
        }
        
        // Sort points by x coordinate and take first k points
        points.sort(Comparator.comparingInt(p -> p.x));
        List<Point> selectedPoints = points.subList(0, k);
        
        System.out.println("\nUsing " + k + " points for interpolation:");
        for (Point p : selectedPoints) {
            System.out.println("  (" + p.x + ", " + p.y + ")");
        }
        
        // Use Lagrange interpolation to find the secret (constant term)
        BigInteger secret = lagrangeInterpolateAtZero(selectedPoints);
        
        System.out.println("\nSecret (constant term): " + secret);
        
        // Verification - reconstruct polynomial and check points
        System.out.println("\nVerification:");
        boolean allMatch = true;
        for (Point p : selectedPoints) {
            BigInteger calculated = lagrangeInterpolateAtPoint(selectedPoints, p.x);
            boolean match = calculated.equals(p.y);
            allMatch &= match;
            
            System.out.println("f(" + p.x + ") = " + calculated + ", expected: " + p.y + ", match: " + (match ? "✓" : "✗"));
        }
        
        System.out.println("\nAll verifications: " + (allMatch ? "PASSED" : "FAILED"));
        System.out.println("\n" + "=".repeat(60));
        System.out.println("SECRET: " + secret);
        System.out.println("=".repeat(60));
    }
    
    // Lagrange interpolation to find f(0) - the secret
    public static BigInteger lagrangeInterpolateAtZero(List<Point> points) {
        Rational result = new Rational(BigInteger.ZERO);
        
        for (int i = 0; i < points.size(); i++) {
            Point pi = points.get(i);
            
            // Calculate Lagrange basis polynomial Li(0)
            Rational li = new Rational(BigInteger.ONE);
            
            for (int j = 0; j < points.size(); j++) {
                if (i != j) {
                    Point pj = points.get(j);
                    // Li(0) *= (0 - xj) / (xi - xj) = -xj / (xi - xj)
                    Rational numerator = new Rational(BigInteger.valueOf(-pj.x));
                    Rational denominator = new Rational(BigInteger.valueOf(pi.x - pj.x));
                    li = li.multiply(numerator.divide(denominator));
                }
            }
            
            // Add yi * Li(0) to result
            Rational term = new Rational(pi.y).multiply(li);
            result = result.add(term);
        }
        
        return result.toInteger();
    }
    
    // Lagrange interpolation to find f(x) for verification
    public static BigInteger lagrangeInterpolateAtPoint(List<Point> points, int x) {
        Rational result = new Rational(BigInteger.ZERO);
        
        for (int i = 0; i < points.size(); i++) {
            Point pi = points.get(i);
            
            // Calculate Lagrange basis polynomial Li(x)
            Rational li = new Rational(BigInteger.ONE);
            
            for (int j = 0; j < points.size(); j++) {
                if (i != j) {
                    Point pj = points.get(j);
                    // Li(x) *= (x - xj) / (xi - xj)
                    Rational numerator = new Rational(BigInteger.valueOf(x - pj.x));
                    Rational denominator = new Rational(BigInteger.valueOf(pi.x - pj.x));
                    li = li.multiply(numerator.divide(denominator));
                }
            }
            
            // Add yi * Li(x) to result
            Rational term = new Rational(pi.y).multiply(li);
            result = result.add(term);
        }
        
        return result.toInteger();
    }
    
    // Convert from any base to decimal
    public static BigInteger convertToDecimal(String value, int base) {
        BigInteger result = BigInteger.ZERO;
        BigInteger power = BigInteger.ONE;
        BigInteger baseBI = BigInteger.valueOf(base);
        
        for (int i = value.length() - 1; i >= 0; i--) {
            char digit = value.charAt(i);
            int digitValue;
            
            if (Character.isDigit(digit)) {
                digitValue = digit - '0';
            } else if (Character.isLetter(digit)) {
                digitValue = Character.toLowerCase(digit) - 'a' + 10;
            } else {
                throw new IllegalArgumentException("Invalid character " + digit);
            }
            
            if (digitValue >= base) {
                throw new IllegalArgumentException("Invalid digit " + digit + " for base " + base);
            }
            
            result = result.add(power.multiply(BigInteger.valueOf(digitValue)));
            
            if (i > 0) {
                power = power.multiply(baseBI);
            }
        }
        
        return result;
    }
    
    // Helper methods for JSON parsing
    private static int extractInt(String json, String pattern) {
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(json);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        throw new RuntimeException("Could not find pattern: " + pattern);
    }
    
    private static String extractString(String json, String pattern) {
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1);
        }
        throw new RuntimeException("Could not find pattern: " + pattern);
    }
    
    // Rational number class for exact arithmetic
    static class Rational {
        private BigInteger numerator;
        private BigInteger denominator;
        
        public Rational(BigInteger value) {
            this.numerator = value;
            this.denominator = BigInteger.ONE;
        }
        
        public Rational(BigInteger num, BigInteger den) {
            if (den.equals(BigInteger.ZERO)) {
                throw new IllegalArgumentException("Denominator cannot be zero");
            }
            
            // Normalize sign
            if (den.signum() < 0) {
                num = num.negate();
                den = den.negate();
            }
            
            // Reduce to lowest terms
            BigInteger gcd = num.gcd(den);
            this.numerator = num.divide(gcd);
            this.denominator = den.divide(gcd);
        }
        
        public Rational add(Rational other) {
            BigInteger newNum = this.numerator.multiply(other.denominator)
                              .add(other.numerator.multiply(this.denominator));
            BigInteger newDen = this.denominator.multiply(other.denominator);
            return new Rational(newNum, newDen);
        }
        
        public Rational subtract(Rational other) {
            BigInteger newNum = this.numerator.multiply(other.denominator)
                              .subtract(other.numerator.multiply(this.denominator));
            BigInteger newDen = this.denominator.multiply(other.denominator);
            return new Rational(newNum, newDen);
        }
        
        public Rational multiply(Rational other) {
            BigInteger newNum = this.numerator.multiply(other.numerator);
            BigInteger newDen = this.denominator.multiply(other.denominator);
            return new Rational(newNum, newDen);
        }
        
        public Rational divide(Rational other) {
            return this.multiply(new Rational(other.denominator, other.numerator));
        }
        
        public Rational abs() {
            return new Rational(numerator.abs(), denominator);
        }
        
        public boolean isZero() {
            return numerator.equals(BigInteger.ZERO);
        }
        
        public boolean equals(Rational other) {
            return this.numerator.equals(other.numerator) && 
                   this.denominator.equals(other.denominator);
        }
        
        public int compareTo(Rational other) {
            BigInteger left = this.numerator.multiply(other.denominator);
            BigInteger right = other.numerator.multiply(this.denominator);
            return left.compareTo(right);
        }
        
        public BigInteger toInteger() {
            if (!denominator.equals(BigInteger.ONE)) {
                // Should be exact for Shamir's Secret Sharing
                if (!numerator.remainder(denominator).equals(BigInteger.ZERO)) {
                    throw new RuntimeException("Expected integer result but got fraction: " + this);
                }
            }
            return numerator.divide(denominator);
        }
        
        @Override
        public String toString() {
            if (denominator.equals(BigInteger.ONE)) {
                return numerator.toString();
            }
            return numerator + "/" + denominator;
        }
    }
    
    // Point class
    static class Point {
        int x;
        BigInteger y;
        
        Point(int x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
    }
}