package dev.mutwakil.androidide.versioncatalog;

public class Java21Syntax {

    // Record Patterns + Pattern Matching
    record Point(int x, int y) {}

    static void patternMatching(Object obj) {
        if (obj instanceof Point(int x, int y)) {
            System.out.println("Point: " + x + ", " + y);
        }
    }

    // Sealed classes
    sealed interface Shape permits Circle, Rectangle {}

    record Circle(double radius) implements Shape {}
    record Rectangle(double width, double height) implements Shape {}

    // Pattern matching for switch
    static double area(Shape shape) {
        return switch (shape) {
            case Circle(double r) -> Math.PI * r * r;
            case Rectangle(double w, double h) -> w * h;
        };
    }

    // String templates are NOT final Java 21 syntax
    // They were preview in Java 21.
    //
    // String message = STR."Hello \{name}";

    // Text blocks
    static String json = """
            {
                "name": "Java",
                "version": 21
            }
            """;

    // var
    static void variables() {
        var name = "Java";
        var version = 21;
        var point = new Point(10, 20);
    }

    // switch expression
    static String classify(int value) {
        return switch (value) {
            case 0 -> "zero";
            case 1, 2, 3 -> "small";
            case 4, 5 -> {
                String result = "medium";
                yield result;
            }
            default -> "large";
        };
    }

    // Record
    record User(
            String name,
            int age
    ) {
        public User {
            if (age < 0) {
                throw new IllegalArgumentException("age");
            }
        }
    }

    // Generic record
    record Box<T>(T value) {}

    // Anonymous class
    static Runnable runnable = new Runnable() {
        @Override
        public void run() {
            System.out.println("Hello");
        }
    };

    public static void main(String[] args) {
        Point point = new Point(10, 20);

        if (point instanceof Point(int x, int y)) {
            System.out.println(x + y);
        }

        Shape shape = new Circle(5);
        System.out.println(area(shape));

        System.out.println(classify(4));

        User user = new User("Mutwakil", 20);
        Box<String> box = new Box<>("Hello");
        patternMatching(point);
        
    }
}