import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class StoreServer {

    static class User {
        final int id;
        final String name;
        final String email;
        final String passwordHash;

        User(int id, String name, String email, String passwordHash) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.passwordHash = passwordHash;
        }
    }

    static class Product {
        final int id;
        final String name;
        final String brand;
        final String category;
        final int mrp;
        final int price;
        final double rating;
        final int reviewsCount;
        final int stock;
        final String imageUrl;
        final String highlights;
        final String description;

        Product(int id, String name, String brand, String category, int mrp, int price,
                double rating, int reviewsCount, int stock, String imageUrl,
                String highlights, String description) {
            this.id = id;
            this.name = name;
            this.brand = brand;
            this.category = category;
            this.mrp = mrp;
            this.price = price;
            this.rating = rating;
            this.reviewsCount = reviewsCount;
            this.stock = stock;
            this.imageUrl = imageUrl;
            this.highlights = highlights;
            this.description = description;
        }
    }

    static class CartItem {
        final int productId;
        int quantity;

        CartItem(int productId, int quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }

    static class OrderItem {
        final int productId;
        final String productName;
        final int unitPrice;
        final int quantity;

        OrderItem(int productId, String productName, int unitPrice, int quantity) {
            this.productId = productId;
            this.productName = productName;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
        }
    }

    static class Order {
        final int id;
        final int userId;
        final int subtotal;
        final int discount;
        final int totalAmount;
        final String address;
        final String paymentMethod;
        final String status;
        final String createdAt;
        final List<OrderItem> items;

        Order(int id, int userId, int subtotal, int discount, int totalAmount,
              String address, String paymentMethod, String status, String createdAt, List<OrderItem> items) {
            this.id = id;
            this.userId = userId;
            this.subtotal = subtotal;
            this.discount = discount;
            this.totalAmount = totalAmount;
            this.address = address;
            this.paymentMethod = paymentMethod;
            this.status = status;
            this.createdAt = createdAt;
            this.items = items;
        }
    }

    private static final AtomicInteger userIdSeq = new AtomicInteger(1);
    private static final AtomicInteger orderIdSeq = new AtomicInteger(5001);

    private static final Map<String, User> usersByEmail = new ConcurrentHashMap<>();
    private static final Map<Integer, User> usersById = new ConcurrentHashMap<>();
    private static final Map<String, Integer> sessions = new ConcurrentHashMap<>();
    private static final Map<Integer, Product> products = new LinkedHashMap<>();
    private static final Map<Integer, Map<Integer, CartItem>> cartsByUser = new ConcurrentHashMap<>();
    private static final Map<Integer, List<Order>> ordersByUser = new ConcurrentHashMap<>();

    public static void main(String[] args) throws IOException {
        seedData();

        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", StoreServer::handlePage);
        server.createContext("/api/auth/register", StoreServer::handleRegister);
        server.createContext("/api/auth/login", StoreServer::handleLogin);
        server.createContext("/api/auth/logout", StoreServer::handleLogout);
        server.createContext("/api/auth/me", StoreServer::handleMe);
        server.createContext("/api/products", StoreServer::handleProducts);
        server.createContext("/api/cart", StoreServer::handleCart);
        server.createContext("/api/orders", StoreServer::handleOrders);

        server.setExecutor(null);
        server.start();
        System.out.println("Vikas Thakur-Style Store running at http://localhost:" + port);
    }

    private static void seedData() {
        User demo = new User(
                userIdSeq.getAndIncrement(),
                "Vikas Thakur",
                "vikas@example.com",
                hashPassword("Pass@123")
        );
        usersByEmail.put(demo.email, demo);
        usersById.put(demo.id, demo);

        addProduct(new Product(
                1,
                "Keychron K2 Pro Wireless Mechanical Keyboard",
                "Keychron",
                "Electronics",
                4999,
                3499,
                4.7,
                1420,
                14,
                "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=600&q=80",
                "75% Layout | Hot-Swappable Tactile Switches | Bluetooth 5.1 & USB-C | RGB Backlit",
                "Compact wireless mechanical keyboard built for coding and gaming with multi-device Bluetooth connectivity and durable double-shot keycaps."
        ));

        addProduct(new Product(
                2,
                "Logitech MX Master 3S Ergonomic Wireless Mouse",
                "Logitech",
                "Electronics",
                9995,
                7495,
                4.8,
                3210,
                18,
                "https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?auto=format&fit=crop&w=600&q=80",
                "8K DPI Sensor | Quiet Clicks | MagSpeed Electromagnetic Wheel | USB-C Fast Charge",
                "Precision ergonomic wireless mouse designed for all-day comfort, ultra-fast scrolling, and seamless multi-computer workflow."
        ));

        addProduct(new Product(
                3,
                "Sony WH-CH720N Active Noise Cancelling Headphones",
                "Sony",
                "Electronics",
                14990,
                8990,
                4.5,
                5890,
                11,
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=600&q=80",
                "35 Hrs Battery | Dual Noise Sensor ANC | Lightweight 192g | Multipoint Connection",
                "Over-ear wireless headphones with Integrated Processor V1 for clear sound, active noise cancellation, and crystal-clear hands-free calls."
        ));

        addProduct(new Product(
                4,
                "Samsung Galaxy Watch6 Classic LTE (43mm)",
                "Samsung",
                "Electronics",
                36999,
                21999,
                4.6,
                2150,
                9,
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=600&q=80",
                "Rotating Bezel | Super AMOLED Display | Body Composition & Sleep Tracking | IP68",
                "Premium stainless steel smartwatch featuring a physical rotating bezel, advanced health monitoring, and Wear OS ecosystem."
        ));

        addProduct(new Product(
                5,
                "Urban Gear Water-Resistant Laptop Backpack (15.6 Inch)",
                "Urban Gear",
                "Fashion",
                2999,
                1399,
                4.4,
                4320,
                25,
                "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=600&q=80",
                "32L Capacity | Padded Laptop Sleeve | Anti-Theft Pocket | Luggage Strap",
                "Everyday commuter and college backpack crafted with tear-resistant fabric, breathable mesh back padding, and dedicated tech compartments."
        ));

        addProduct(new Product(
                6,
                "Milton Thermosteel Flip Lid Vacuum Flask (1000 ml)",
                "Milton",
                "Home & Lifestyle",
                1299,
                849,
                4.5,
                9840,
                32,
                "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=600&q=80",
                "24 Hrs Hot & Cold | 304 Grade Stainless Steel | Leak-Proof | Easy Carry Strap",
                "Double-walled vacuum insulated stainless steel bottle that retains beverage temperature for up to 24 hours."
        ));

        addProduct(new Product(
                7,
                "Philips Digital Air Fryer HD9252/90 (4.1 Litre)",
                "Philips",
                "Appliances",
                11995,
                7999,
                4.6,
                6410,
                8,
                "https://images.unsplash.com/photo-1626082927389-6cd097cdc6ec?auto=format&fit=crop&w=600&q=80",
                "Rapid Air Technology | Touch Panel with 7 Presets | Up to 90% Less Fat | 1400W",
                "Healthy cooking digital air fryer with keep-warm function, dishwasher-safe basket, and NutriU recipe support."
        ));

        addProduct(new Product(
                8,
                "Nike Revolution 7 Running Shoes for Men",
                "Nike",
                "Fashion",
                3695,
                2795,
                4.3,
                1870,
                20,
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=600&q=80",
                "Soft Foam Midsole | Breathable Mesh Upper | Generative Traction Outsole",
                "Lightweight cushioned road running shoes built for daily training, walking, and all-day comfort."
        ));

        // Add 96 more products. Together with the 8 products above, the store has 104.
        String[][] catalog = {
                {"Electronics", "Smartphone", "Tablet", "Bluetooth Speaker", "Power Bank", "USB-C Hub", "Webcam", "Portable SSD", "Wireless Earbuds"},
                {"Fashion", "Cotton T-Shirt", "Casual Shirt", "Denim Jeans", "Hooded Sweatshirt", "Winter Jacket", "Track Pants", "Formal Blazer", "Printed Kurta"},
                {"Home & Lifestyle", "Ceramic Dinner Set", "Cotton Bedsheet", "Table Lamp", "Wall Clock", "Storage Organizer", "Cushion Cover Set", "Laundry Basket", "Decorative Vase"},
                {"Appliances", "Mixer Grinder", "Electric Kettle", "Room Heater", "Ceiling Fan", "Induction Cooktop", "Steam Iron", "Hand Blender", "Toaster"},
                {"Beauty", "Face Wash", "Moisturizing Cream", "Sunscreen Lotion", "Shampoo", "Hair Conditioner", "Body Lotion", "Perfume", "Beard Grooming Kit"},
                {"Sports", "Cricket Bat", "Football", "Yoga Mat", "Skipping Rope", "Badminton Racket", "Gym Gloves", "Water Bottle", "Resistance Bands"},
                {"Books", "Java Programming Guide", "Data Structures Handbook", "Database Systems Book", "Web Development Guide", "Operating Systems Textbook", "Computer Networks Book", "Machine Learning Basics", "Software Engineering Guide"},
                {"Toys", "Building Blocks Set", "Remote Control Car", "Puzzle Board", "Board Game", "Art & Craft Kit", "Soft Toy", "Learning Laptop Toy", "Science Experiment Kit"},
                {"Grocery", "Almonds Pack", "Cashew Nuts Pack", "Organic Honey", "Green Tea Pack", "Oats Pack", "Peanut Butter Jar", "Basmati Rice Bag", "Mixed Dry Fruits"},
                {"Furniture", "Study Table", "Office Chair", "Bookshelf", "Bedside Table", "Shoe Rack", "Computer Desk", "Folding Chair", "TV Cabinet"},
                {"Accessories", "Laptop Sleeve", "Travel Pouch", "Leather Wallet", "Analog Watch", "Sunglasses", "Keychain Set", "Card Holder", "Cap"},
                {"Footwear", "Running Shoes", "Casual Sneakers", "Formal Shoes", "Sports Sandals", "Walking Shoes", "Slip-On Shoes", "Canvas Shoes", "Training Shoes"}
        };

        String[][] brands = {
                {"Samsung", "Lenovo", "JBL", "Ambrane", "Portronics", "Logitech", "SanDisk", "boAt"},
                {"Roadster", "Allen Solly", "Levi's", "Puma", "Wildcraft", "Adidas", "Van Heusen", "Manyavar"},
                {"Corelle", "D'Decor", "Philips", "Ajanta", "Home Centre", "Spaces", "Cello", "Ikea"},
                {"Bajaj", "Prestige", "Havells", "Orient", "Pigeon", "Philips", "Inalsa", "Morphy Richards"},
                {"Nivea", "Cetaphil", "Neutrogena", "Dove", "L'Oreal", "Vaseline", "Denver", "Philips"},
                {"SG", "Nivia", "Boldfit", "Strauss", "Yonex", "Cosco", "Milton", "Decathlon"},
                {"Pearson", "McGraw Hill", "Wiley", "BPB Publications", "Oxford", "PHI Learning", "Packt", "Pearson"},
                {"LEGO", "Rastar", "Funskool", "Hasbro", "Skillmatics", "Hamleys", "VTech", "Smartivity"},
                {"Happilo", "Farmley", "Dabur", "Tetley", "Quaker", "Pintola", "India Gate", "Happilo"},
                {"Wakefit", "Green Soul", "Ikea", "Nilkamal", "Cello", "Featherlite", "Amazon Basics", "Urban Ladder"},
                {"Amazon Basics", "Safari", "Wildcraft", "Titan", "Fastrack", "Skybags", "Tommy Hilfiger", "Puma"},
                {"Campus", "Skechers", "Bata", "Puma", "Red Tape", "Woodland", "Converse", "Asics"}
        };

        String[] images = {
                "https://images.unsplash.com/photo-151 gadget?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1529139574466-a303027c1d8b?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-157⟂?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1608248543803-ba4f8c70ae0b?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1517649763962-0c623066013b?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1507842217343-583bb7270b66?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1558877385-81a1d7e7e3c7?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1555041469-a586c61ea9bc?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=600&q=80",
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=600&q=80"
        };

        int productId = 9;
        Random random = new Random(2026);
        for (int c = 0; c < catalog.length; c++) {
            String category = catalog[c][0];
            for (int i = 1; i < catalog[c].length; i++) {
                String item = catalog[c][i];
                String brand = brands[c][i - 1];
                int mrp = 499 + random.nextInt(15000);
                int price = Math.max(199, (int) (mrp * (0.65 + random.nextDouble() * 0.20)));
                double rating = 3.8 + random.nextInt(13) / 10.0;
                int reviewCount = 100 + random.nextInt(9000);
                int stock = 5 + random.nextInt(46);

                addProduct(new Product(
                        productId,
                        brand + " " + item + " " + (100 + productId),
                        brand,
                        category,
                        mrp,
                        price,
                        rating,
                        reviewCount,
                        stock,
                        images[c],
                        "Quality Build | Great Value | Easy to Use | Reliable Performance",
                        brand + " " + item + " designed for everyday use with dependable quality and practical features."
                ));
                productId++;
            }
        }
    }

    private static void addProduct(Product p) {
        products.put(p.id, p);
    }

    private static void handlePage(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        byte[] bytes = buildHtmlPage().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void handleRegister(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> body = parseSimpleJson(readBody(ex));
        String name = trim(body.get("name"));
        String email = trim(body.get("email")).toLowerCase(Locale.ROOT);
        String password = body.getOrDefault("password", "");

        if (name.isEmpty() || email.isEmpty() || password.length() < 6) {
            sendJson(ex, 400, "{\"error\":\"Name, valid email, and password (min 6 chars) are required.\"}");
            return;
        }
        if (usersByEmail.containsKey(email)) {
            sendJson(ex, 409, "{\"error\":\"Email is already registered.\"}");
            return;
        }

        User user = new User(userIdSeq.getAndIncrement(), name, email, hashPassword(password));
        usersByEmail.put(email, user);
        usersById.put(user.id, user);

        String token = createSession(user.id);
        setSessionCookie(ex, token);
        sendJson(ex, 201, "{\"user\":" + userJson(user) + "}");
    }

    private static void handleLogin(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> body = parseSimpleJson(readBody(ex));
        String email = trim(body.get("email")).toLowerCase(Locale.ROOT);
        String password = body.getOrDefault("password", "");

        User user = usersByEmail.get(email);
        if (user == null || !user.passwordHash.equals(hashPassword(password))) {
            sendJson(ex, 401, "{\"error\":\"Invalid email or password. Register first if you are a new user.\"}");
            return;
        }

        String token = createSession(user.id);
        setSessionCookie(ex, token);
        sendJson(ex, 200, "{\"user\":" + userJson(user) + "}");
    }

    private static void handleLogout(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        String token = getSessionToken(ex);
        if (token != null) sessions.remove(token);
        ex.getResponseHeaders().add("Set-Cookie", "SID=; Path=/; Max-Age=0; HttpOnly");
        sendJson(ex, 200, "{\"ok\":true}");
    }

    private static void handleMe(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        User user = getAuthenticatedUser(ex);
        sendJson(ex, 200, user == null ? "{\"user\":null}" : "{\"user\":" + userJson(user) + "}");
    }

    private static void handleProducts(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        String path = ex.getRequestURI().getPath();
        String prefix = "/api/products/";
        if (path.startsWith(prefix) && path.length() > prefix.length()) {
            try {
                int id = Integer.parseInt(path.substring(prefix.length()));
                Product p = products.get(id);
                if (p == null) {
                    sendJson(ex, 404, "{\"error\":\"Product not found\"}");
                    return;
                }
                sendJson(ex, 200, "{\"product\":" + productJson(p) + "}");
                return;
            } catch (NumberFormatException e) {
                sendJson(ex, 400, "{\"error\":\"Invalid product ID\"}");
                return;
            }
        }

        StringBuilder sb = new StringBuilder("{\"products\":[");
        boolean first = true;
        for (Product p : products.values()) {
            if (!first) sb.append(',');
            sb.append(productJson(p));
            first = false;
        }
        sb.append("]}");
        sendJson(ex, 200, sb.toString());
    }

    private static void handleCart(HttpExchange ex) throws IOException {
        User user = getAuthenticatedUser(ex);
        if (user == null) {
            sendJson(ex, 401, "{\"error\":\"Please login to manage your cart.\"}");
            return;
        }

        String method = ex.getRequestMethod().toUpperCase(Locale.ROOT);
        Map<Integer, CartItem> cart = cartsByUser.computeIfAbsent(user.id, k -> new ConcurrentHashMap<>());

        if ("GET".equals(method)) {
            sendJson(ex, 200, cartJson(cart));
            return;
        }

        if ("POST".equals(method)) {
            Map<String, String> body = parseSimpleJson(readBody(ex));
            int productId = parseIntSafe(body.get("productId"), -1);
            int delta = parseIntSafe(body.get("delta"), 1);

            Product p = products.get(productId);
            if (p == null) {
                sendJson(ex, 400, "{\"error\":\"Product not found.\"}");
                return;
            }

            synchronized (cart) {
                CartItem existing = cart.get(productId);
                int currentQty = existing == null ? 0 : existing.quantity;
                int nextQty = currentQty + delta;

                if (nextQty <= 0) {
                    cart.remove(productId);
                } else if (nextQty > p.stock) {
                    sendJson(ex, 400, "{\"error\":\"Only " + p.stock + " units left in stock.\"}");
                    return;
                } else {
                    cart.put(productId, new CartItem(productId, nextQty));
                }
            }
            sendJson(ex, 200, cartJson(cart));
            return;
        }

        if ("DELETE".equals(method)) {
            String query = ex.getRequestURI().getRawQuery();
            int productId = -1;
            if (query != null) {
                for (String pair : query.split("&")) {
                    String[] kv = pair.split("=", 2);
                    if (kv.length == 2 && "productId".equals(kv[0])) {
                        productId = parseIntSafe(kv[1], -1);
                    }
                }
            }
            if (productId != -1) cart.remove(productId);
            sendJson(ex, 200, cartJson(cart));
            return;
        }

        sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
    }

    private static void handleOrders(HttpExchange ex) throws IOException {
        User user = getAuthenticatedUser(ex);
        if (user == null) {
            sendJson(ex, 401, "{\"error\":\"Please login to place or view orders.\"}");
            return;
        }

        String method = ex.getRequestMethod().toUpperCase(Locale.ROOT);
        List<Order> userOrders = ordersByUser.computeIfAbsent(user.id, k -> Collections.synchronizedList(new ArrayList<>()));

        if ("GET".equals(method)) {
            StringBuilder sb = new StringBuilder("{\"orders\":[");
            synchronized (userOrders) {
                for (int i = 0; i < userOrders.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(orderJson(userOrders.get(i)));
                }
            }
            sb.append("]}");
            sendJson(ex, 200, sb.toString());
            return;
        }

        if ("POST".equals(method)) {
            Map<String, String> body = parseSimpleJson(readBody(ex));
            String address = trim(body.get("address"));
            String paymentMethod = trim(body.get("paymentMethod"));
            String coupon = trim(body.get("coupon")).toUpperCase(Locale.ROOT);

            if (address.isEmpty()) {
                sendJson(ex, 400, "{\"error\":\"Please enter a delivery address.\"}");
                return;
            }
            if (paymentMethod.isEmpty()) paymentMethod = "UPI";

            Map<Integer, CartItem> cart = cartsByUser.computeIfAbsent(user.id, k -> new ConcurrentHashMap<>());
            synchronized (cart) {
                if (cart.isEmpty()) {
                    sendJson(ex, 400, "{\"error\":\"Your cart is empty.\"}");
                    return;
                }

                for (CartItem ci : cart.values()) {
                    Product p = products.get(ci.productId);
                    if (p == null || ci.quantity > p.stock) {
                        sendJson(ex, 400, "{\"error\":\"One or more items are out of stock.\"}");
                        return;
                    }
                }

                List<OrderItem> orderItems = new ArrayList<>();
                int subtotal = 0;
                for (CartItem ci : cart.values()) {
                    Product old = products.get(ci.productId);
                    Product updated = new Product(
                            old.id, old.name, old.brand, old.category, old.mrp, old.price,
                            old.rating, old.reviewsCount, old.stock - ci.quantity,
                            old.imageUrl, old.highlights, old.description
                    );
                    products.put(old.id, updated);
                    orderItems.add(new OrderItem(old.id, old.name, old.price, ci.quantity));
                    subtotal += old.price * ci.quantity;
                }

                int discount = "FLIP10".equals(coupon) ? (int) Math.round(subtotal * 0.10) : 0;
                int finalTotal = Math.max(0, subtotal - discount);
                String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));

                Order order = new Order(
                        orderIdSeq.getAndIncrement(),
                        user.id,
                        subtotal,
                        discount,
                        finalTotal,
                        address,
                        paymentMethod,
                        "Confirmed - Dispatched Soon",
                        timestamp,
                        orderItems
                );
                userOrders.add(0, order);
                cart.clear();

                sendJson(ex, 201, "{\"order\":" + orderJson(order) + "}");
            }
            return;
        }

        sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
    }

    private static String createSession(int userId) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, userId);
        return token;
    }

    private static void setSessionCookie(HttpExchange ex, String token) {
        ex.getResponseHeaders().add("Set-Cookie", "SID=" + token + "; Path=/; HttpOnly; SameSite=Lax");
    }

    private static String getSessionToken(HttpExchange ex) {
        Headers headers = ex.getRequestHeaders();
        List<String> cookies = headers.get("Cookie");
        if (cookies == null) return null;
        for (String line : cookies) {
            for (String part : line.split(";")) {
                String t = part.trim();
                if (t.startsWith("SID=")) return t.substring(4);
            }
        }
        return null;
    }

    private static User getAuthenticatedUser(HttpExchange ex) {
        String token = getSessionToken(ex);
        if (token == null) return null;
        Integer userId = sessions.get(token);
        return userId == null ? null : usersById.get(userId);
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String hashPassword(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static int parseIntSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static Map<String, String> parseSimpleJson(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null) return map;
        String s = raw.trim();
        if (s.startsWith("{")) s = s.substring(1);
        if (s.endsWith("}")) s = s.substring(0, s.length() - 1);

        boolean inQuotes = false, escaped = false;
        StringBuilder current = new StringBuilder();
        List<String> tokens = new ArrayList<>();

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (escaped) {
                current.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
                current.append(c);
            } else if (c == '"') {
                inQuotes = !inQuotes;
                current.append(c);
            } else if (c == ',' && !inQuotes) {
                tokens.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) tokens.add(current.toString());

        for (String token : tokens) {
            int colon = findTopLevelColon(token);
            if (colon > 0) {
                map.put(unquote(token.substring(0, colon)), unquote(token.substring(colon + 1)));
            }
        }
        return map;
    }

    private static int findTopLevelColon(String s) {
        boolean inQuotes = false, escaped = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (escaped) escaped = false;
            else if (c == '\\') escaped = true;
            else if (c == '"') inQuotes = !inQuotes;
            else if (c == ':' && !inQuotes) return i;
        }
        return -1;
    }

    private static String unquote(String s) {
        String t = s.trim();
        if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            t = t.substring(1, t.length() - 1);
        }
        return t.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private static String userJson(User u) {
        return "{\"id\":" + u.id
                + ",\"name\":\"" + escapeJson(u.name) + "\""
                + ",\"email\":\"" + escapeJson(u.email) + "\"}";
    }

    private static String productJson(Product p) {
        int discountPct = p.mrp > 0 ? (int) Math.round(((p.mrp - p.price) * 100.0) / p.mrp) : 0;
        return "{\"id\":" + p.id
                + ",\"name\":\"" + escapeJson(p.name) + "\""
                + ",\"brand\":\"" + escapeJson(p.brand) + "\""
                + ",\"category\":\"" + escapeJson(p.category) + "\""
                + ",\"mrp\":" + p.mrp
                + ",\"price\":" + p.price
                + ",\"discountPct\":" + discountPct
                + ",\"rating\":" + p.rating
                + ",\"reviewsCount\":" + p.reviewsCount
                + ",\"stock\":" + p.stock
                + ",\"imageUrl\":\"" + escapeJson(p.imageUrl) + "\""
                + ",\"highlights\":\"" + escapeJson(p.highlights) + "\""
                + ",\"description\":\"" + escapeJson(p.description) + "\"}";
    }

    private static String cartJson(Map<Integer, CartItem> cart) {
        int totalPrice = 0;
        int totalMrp = 0;
        int totalItems = 0;
        StringBuilder items = new StringBuilder("[");
        boolean first = true;
        for (CartItem ci : cart.values()) {
            Product p = products.get(ci.productId);
            if (p == null) continue;
            if (!first) items.append(',');
            int lineTotal = p.price * ci.quantity;
            totalPrice += lineTotal;
            totalMrp += p.mrp * ci.quantity;
            totalItems += ci.quantity;
            items.append("{\"productId\":").append(p.id)
                    .append(",\"name\":\"").append(escapeJson(p.name)).append("\"")
                    .append(",\"brand\":\"").append(escapeJson(p.brand)).append("\"")
                    .append(",\"imageUrl\":\"").append(escapeJson(p.imageUrl)).append("\"")
                    .append(",\"mrp\":").append(p.mrp)
                    .append(",\"price\":").append(p.price)
                    .append(",\"quantity\":").append(ci.quantity)
                    .append(",\"lineTotal\":").append(lineTotal)
                    .append("}");
            first = false;
        }
        items.append("]");
        return "{\"items\":" + items
                + ",\"totalMrp\":" + totalMrp
                + ",\"totalDiscount\":" + (totalMrp - totalPrice)
                + ",\"totalAmount\":" + totalPrice
                + ",\"totalItems\":" + totalItems + "}";
    }

    private static String orderJson(Order o) {
        StringBuilder items = new StringBuilder("[");
        for (int i = 0; i < o.items.size(); i++) {
            if (i > 0) items.append(',');
            OrderItem oi = o.items.get(i);
            items.append("{\"productId\":").append(oi.productId)
                    .append(",\"productName\":\"").append(escapeJson(oi.productName)).append("\"")
                    .append(",\"unitPrice\":").append(oi.unitPrice)
                    .append(",\"quantity\":").append(oi.quantity)
                    .append("}");
        }
        items.append("]");
        return "{\"id\":" + o.id
                + ",\"subtotal\":" + o.subtotal
                + ",\"discount\":" + o.discount
                + ",\"totalAmount\":" + o.totalAmount
                + ",\"address\":\"" + escapeJson(o.address) + "\""
                + ",\"paymentMethod\":\"" + escapeJson(o.paymentMethod) + "\""
                + ",\"status\":\"" + escapeJson(o.status) + "\""
                + ",\"createdAt\":\"" + escapeJson(o.createdAt) + "\""
                + ",\"items\":" + items + "}";
    }

    private static String buildHtmlPage() {
        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Vikas Thakur Clone — CodeAlpha Store</title>
  <style>
    :root {
      --fk-blue: #2874f0;
      --fk-blue-dark: #1b5ec7;
      --fk-yellow: #ffe500;
      --fk-orange: #fb641b;
      --fk-amber: #ff9f00;
      --fk-green: #388e3c;
      --bg: #f1f3f6;
      --card: #ffffff;
      --text: #212121;
      --muted: #878787;
      --border: #e0e0e0;
    }
    * { box-sizing: border-box; margin: 0; padding: 0; font-family: Roboto, Arial, sans-serif; }
    body { background: var(--bg); color: var(--text); }

    /* Top Vikas Thakur Navbar */
    .navbar {
      background: var(--fk-blue);
      color: #fff;
      position: sticky;
      top: 0;
      z-index: 100;
      box-shadow: 0 2px 6px rgba(0,0,0,0.16);
    }
    .nav-inner {
      max-width: 1280px;
      margin: 0 auto;
      padding: 10px 18px;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 16px;
    }
    .brand {
      display: flex;
      flex-direction: column;
      line-height: 1.1;
      cursor: pointer;
    }
    .brand-title {
      font-size: 1.35rem;
      font-weight: 800;
      font-style: italic;
      letter-spacing: 0.3px;
    }
    .brand-sub {
      font-size: 0.72rem;
      font-style: italic;
      color: #f0f0f0;
    }
    .brand-sub span { color: var(--fk-yellow); font-weight: 700; }

    .search-wrap {
      flex: 1;
      min-width: 240px;
      max-width: 560px;
      display: flex;
      background: #fff;
      border-radius: 3px;
      overflow: hidden;
      box-shadow: 0 1px 3px rgba(0,0,0,0.15);
    }
    .search-wrap input {
      flex: 1;
      border: none;
      padding: 9px 14px;
      font-size: 0.92rem;
      outline: none;
    }
    .search-wrap button {
      background: #fff;
      color: var(--fk-blue);
      border: none;
      padding: 0 14px;
      font-weight: 700;
      cursor: pointer;
    }

    .nav-actions {
      display: flex;
      align-items: center;
      gap: 14px;
      margin-left: auto;
    }
    .btn-white {
      background: #fff;
      color: var(--fk-blue);
      border: none;
      padding: 7px 22px;
      font-weight: 700;
      border-radius: 2px;
      cursor: pointer;
      font-size: 0.9rem;
    }
    .nav-link {
      color: #fff;
      font-weight: 600;
      font-size: 0.92rem;
      cursor: pointer;
      display: flex;
      align-items: center;
      gap: 6px;
      background: none;
      border: none;
    }
    .cart-pill {
      background: #ff6161;
      color: #fff;
      font-size: 0.75rem;
      padding: 2px 7px;
      border-radius: 10px;
      font-weight: 700;
    }

    /* Category Strip */
    .cat-bar {
      background: #fff;
      border-bottom: 1px solid var(--border);
      box-shadow: 0 1px 2px rgba(0,0,0,0.05);
    }
    .cat-inner {
      max-width: 1280px;
      margin: 0 auto;
      padding: 10px 18px;
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 10px;
    }
    .cat-tabs { display: flex; flex-wrap: wrap; gap: 8px; }
    .cat-tab {
      background: #f5f7fa;
      border: 1px solid #e2e8f0;
      padding: 6px 14px;
      border-radius: 18px;
      font-size: 0.85rem;
      font-weight: 600;
      cursor: pointer;
      color: var(--text);
    }
    .cat-tab.active {
      background: var(--fk-blue);
      color: #fff;
      border-color: var(--fk-blue);
    }
    .sort-select {
      padding: 6px 10px;
      border: 1px solid var(--border);
      border-radius: 4px;
      font-size: 0.85rem;
      background: #fff;
    }

    /* Main Container */
    .main {
      max-width: 1280px;
      margin: 16px auto;
      padding: 0 14px;
    }

    /* Promo Banner */
    .hero-banner {
      background: linear-gradient(90deg, #172337 0%, #2874f0 100%);
      color: #fff;
      border-radius: 4px;
      padding: 20px 26px;
      margin-bottom: 16px;
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
    }
    .hero-banner h2 { font-size: 1.4rem; margin-bottom: 4px; }
    .hero-banner p { font-size: 0.9rem; opacity: 0.92; }
    .coupon-tag {
      background: var(--fk-yellow);
      color: #111;
      padding: 6px 12px;
      border-radius: 3px;
      font-weight: 800;
      font-size: 0.85rem;
    }

    .toast {
      padding: 11px 16px;
      border-radius: 4px;
      margin-bottom: 14px;
      font-size: 0.9rem;
      font-weight: 500;
      display: none;
    }
    .toast.ok { display: block; background: #e8f5e9; color: #1b5e20; border: 1px solid #a5d6a7; }
    .toast.err { display: block; background: #ffebee; color: #b71c1c; border: 1px solid #ef9a9a; }

    /* Layout Grid */
    .layout {
      display: grid;
      grid-template-columns: 1fr 370px;
      gap: 16px;
      align-items: start;
    }
    @media (max-width: 960px) {
      .layout { grid-template-columns: 1fr; }
    }

    .panel {
      background: var(--card);
      border-radius: 4px;
      box-shadow: 0 1px 3px rgba(0,0,0,0.08);
      padding: 16px;
      margin-bottom: 16px;
    }
    .panel-title {
      font-size: 1.1rem;
      font-weight: 700;
      padding-bottom: 12px;
      margin-bottom: 14px;
      border-bottom: 1px solid var(--border);
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    /* Product Cards Grid */
    .product-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(235px, 1fr));
      gap: 14px;
    }
    .p-card {
      border: 1px solid #f0f0f0;
      border-radius: 4px;
      padding: 12px;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      transition: box-shadow 0.2s, transform 0.15s;
      background: #fff;
    }
    .p-card:hover {
      box-shadow: 0 4px 14px rgba(0,0,0,0.12);
      transform: translateY(-2px);
    }
    .p-img-box {
      width: 100%;
      height: 170px;
      display: flex;
      align-items: center;
      justify-content: center;
      background: #fafafa;
      border-radius: 4px;
      overflow: hidden;
      margin-bottom: 10px;
      cursor: pointer;
    }
    .p-img-box img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
    .p-brand {
      font-size: 0.75rem;
      color: var(--muted);
      font-weight: 700;
      text-transform: uppercase;
    }
    .p-name {
      font-size: 0.93rem;
      font-weight: 500;
      margin: 4px 0 6px;
      line-height: 1.35;
      cursor: pointer;
      color: var(--text);
    }
    .p-name:hover { color: var(--fk-blue); }
    .rating-row {
      display: flex;
      align-items: center;
      gap: 6px;
      margin-bottom: 8px;
      font-size: 0.8rem;
    }
    .rating-badge {
      background: var(--fk-green);
      color: #fff;
      padding: 2px 6px;
      border-radius: 3px;
      font-weight: 700;
      font-size: 0.75rem;
    }
    .price-row {
      display: flex;
      align-items: baseline;
      flex-wrap: wrap;
      gap: 7px;
      margin-bottom: 4px;
    }
    .price-now { font-size: 1.12rem; font-weight: 700; }
    .price-mrp { font-size: 0.84rem; color: var(--muted); text-decoration: line-through; }
    .price-off { font-size: 0.82rem; color: var(--fk-green); font-weight: 700; }
    .delivery-tag { font-size: 0.76rem; color: #2e7d32; font-weight: 600; margin-bottom: 10px; }

    .card-btns {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 8px;
      margin-top: 8px;
    }
    .btn-cart {
      background: var(--fk-amber);
      color: #fff;
      border: none;
      padding: 9px 8px;
      font-weight: 700;
      border-radius: 2px;
      cursor: pointer;
      font-size: 0.82rem;
    }
    .btn-buy {
      background: var(--fk-orange);
      color: #fff;
      border: none;
      padding: 9px 8px;
      font-weight: 700;
      border-radius: 2px;
      cursor: pointer;
      font-size: 0.82rem;
    }
    .btn-cart:disabled, .btn-buy:disabled { opacity: 0.5; cursor: not-allowed; }

    /* Cart & Price Details */
    .cart-row {
      display: flex;
      gap: 10px;
      padding: 12px 0;
      border-bottom: 1px solid var(--border);
    }
    .cart-row img {
      width: 58px;
      height: 58px;
      object-fit: cover;
      border-radius: 4px;
      border: 1px solid #eee;
    }
    .qty-controls {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-top: 6px;
    }
    .qty-btn {
      width: 26px;
      height: 26px;
      border-radius: 50%;
      border: 1px solid #c2c2c2;
      background: #fff;
      font-weight: 700;
      cursor: pointer;
    }
    .price-table {
      margin-top: 12px;
      padding-top: 10px;
      border-top: 1px dashed var(--border);
      font-size: 0.9rem;
    }
    .price-line {
      display: flex;
      justify-content: space-between;
      margin-bottom: 8px;
    }
    .price-total {
      display: flex;
      justify-content: space-between;
      font-weight: 700;
      font-size: 1.05rem;
      padding-top: 10px;
      border-top: 1px dashed var(--border);
    }
    .checkout-form {
      margin-top: 14px;
      display: flex;
      flex-direction: column;
      gap: 9px;
    }
    .checkout-form input, .checkout-form select {
      width: 100%;
      padding: 8px 10px;
      border: 1px solid var(--border);
      border-radius: 3px;
      font-size: 0.88rem;
    }
    .btn-place-order {
      background: var(--fk-orange);
      color: #fff;
      border: none;
      padding: 12px;
      font-size: 0.95rem;
      font-weight: 700;
      border-radius: 2px;
      cursor: pointer;
      letter-spacing: 0.3px;
    }

    /* Orders */
    .order-card {
      border: 1px solid var(--border);
      border-radius: 4px;
      padding: 12px;
      margin-bottom: 10px;
      background: #fafafa;
    }
    .status-dot {
      display: inline-block;
      width: 9px;
      height: 9px;
      border-radius: 50%;
      background: var(--fk-green);
      margin-right: 6px;
    }

    /* Modal */
    .modal-bg {
      position: fixed;
      inset: 0;
      background: rgba(0,0,0,0.55);
      display: none;
      align-items: center;
      justify-content: center;
      padding: 16px;
      z-index: 200;
    }
    .modal-bg.open { display: flex; }
    .modal-box {
      background: #fff;
      max-width: 680px;
      width: 100%;
      border-radius: 4px;
      padding: 22px;
      max-height: 90vh;
      overflow-y: auto;
    }
    .detail-grid {
      display: grid;
      grid-template-columns: 240px 1fr;
      gap: 18px;
    }
    @media (max-width: 640px) { .detail-grid { grid-template-columns: 1fr; } }
    .auth-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 18px;
    }
    @media (max-width: 640px) { .auth-grid { grid-template-columns: 1fr; } }
    .auth-box {
      display: flex;
      flex-direction: column;
      gap: 10px;
    }
    .auth-box input {
      padding: 9px 11px;
      border: 1px solid var(--border);
      border-radius: 3px;
    }
  </style>
</head>
<body>

  <!-- Vikas Thakur Blue Header -->
  <header class="navbar">
    <div class="nav-inner">
      <div class="brand" onclick="resetFilters()">
        <span class="brand-title">Vikas Thakur</span>
        <span class="brand-sub">Explore <span>Plus ✦</span></span>
      </div>

      <div class="search-wrap">
        <input id="searchInput" type="text" placeholder="Search for products, brands and more..." oninput="renderProducts()" />
        <button onclick="renderProducts()">🔍</button>
      </div>

      <div class="nav-actions" id="navAuth"></div>
    </div>
  </header>

  <!-- Category & Sort Bar -->
  <div class="cat-bar">
    <div class="cat-inner">
      <div class="cat-tabs" id="catTabs"></div>
      <select id="sortSelect" class="sort-select" onchange="renderProducts()">
        <option value="featured">Sort by: Popularity</option>
        <option value="low">Price -- Low to High</option>
        <option value="high">Price -- High to Low</option>
        <option value="rating">Customer Rating</option>
      </select>
    </div>
  </div>

  <div class="main">
    <div class="hero-banner">
      <div>
        <h2>Big Billion Tech & Lifestyle Sale</h2>
        <p>Top Deals on Electronics, Fashion, Home & Kitchen with Free Express Delivery</p>
      </div>
      <div class="coupon-tag">USE CODE: FLIP10 FOR EXTRA 10% OFF</div>
    </div>

    <div id="toast" class="toast"></div>

    <div class="layout">
      <!-- Left Column: Product Catalog & Orders -->
      <div>
        <div class="panel">
          <div class="panel-title">
            <span id="catalogHeading">Top Deals For You</span>
            <span id="productCount" style="font-size:0.85rem; color:var(--muted); font-weight:500;"></span>
          </div>
          <div id="productGrid" class="product-grid"></div>
        </div>

        <div class="panel" id="ordersSection">
          <div class="panel-title">
            <span>My Orders</span>
          </div>
          <div id="orderList"><p style="color:var(--muted); font-size:0.9rem;">Login to track your orders.</p></div>
        </div>
      </div>

      <!-- Right Column: Shopping Cart & Checkout -->
      <div>
        <div class="panel">
          <div class="panel-title">
            <span>My Cart</span>
            <span id="cartHeaderCount" style="font-size:0.85rem; color:var(--fk-blue);">0 items</span>
          </div>
          <div id="cartContainer"><p style="color:var(--muted); font-size:0.9rem;">Login to view and manage your cart.</p></div>
        </div>
      </div>
    </div>
  </div>

  <!-- Product Details Modal -->
  <div id="productModal" class="modal-bg" onclick="if(event.target===this) closeProductModal()">
    <div class="modal-box" id="productModalContent"></div>
  </div>

  <!-- Login / Register Modal -->
  <div id="authModal" class="modal-bg" onclick="if(event.target===this) closeAuthModal()">
    <div class="modal-box">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px;">
        <h3>Welcome to Vikas Thakur Store</h3>
        <button onclick="closeAuthModal()" style="border:none; background:none; font-size:1.2rem; cursor:pointer;">✕</button>
      </div>
      <div class="auth-grid">
        <div class="auth-box">
          <h4>Login</h4>
          <input id="loginEmail" type="email" placeholder="Email (vikas@example.com)" />
          <input id="loginPassword" type="password" placeholder="Password (Pass@123)" />
          <button class="btn-buy" onclick="login()">LOGIN</button>
        </div>
        <div class="auth-box">
          <h4>New User? Register</h4>
          <input id="regName" type="text" placeholder="Full Name" />
          <input id="regEmail" type="email" placeholder="Email Address" />
          <input id="regPassword" type="password" placeholder="Password (min 6 chars)" />
          <button class="btn-cart" onclick="registerUser()">CREATE ACCOUNT</button>
        </div>
      </div>
    </div>
  </div>

  <script>
    let allProducts = [];
    let selectedCategory = 'All';
    let currentUser = null;

    function showToast(msg, isError = false) {
      const el = document.getElementById('toast');
      el.textContent = msg;
      el.className = 'toast ' + (isError ? 'err' : 'ok');
      setTimeout(() => { el.className = 'toast'; }, 4000);
    }

    async function api(url, options = {}) {
      const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json' },
        ...options
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Something went wrong');
      return data;
    }

    function openAuthModal() { document.getElementById('authModal').classList.add('open'); }
    function closeAuthModal() { document.getElementById('authModal').classList.remove('open'); }
    function closeProductModal() { document.getElementById('productModal').classList.remove('open'); }

    async function loadSession() {
      const data = await api('/api/auth/me');
      currentUser = data.user;
      renderNavbar();
      if (currentUser) {
        await Promise.all([loadCart(), loadOrders()]);
      } else {
        document.getElementById('cartHeaderCount').textContent = '0 items';
        document.getElementById('cartContainer').innerHTML = '<p style="color:var(--muted); font-size:0.9rem;">Login to add products and place orders.</p>';
        document.getElementById('orderList').innerHTML = '<p style="color:var(--muted); font-size:0.9rem;">Login to view your order history.</p>';
      }
    }

    function renderNavbar() {
      const nav = document.getElementById('navAuth');
      if (currentUser) {
        nav.innerHTML = `
          <span style="font-size:0.9rem; font-weight:600;">Hi, ${esc(currentUser.name)}</span>
          <a href="#ordersSection" class="nav-link" style="text-decoration:none;">Orders</a>
          <button class="btn-white" onclick="logout()">Logout</button>
        `;
      } else {
        nav.innerHTML = `
          <button class="btn-white" onclick="openAuthModal()">Login / Sign Up</button>
        `;
      }
    }

    async function login() {
      try {
        const email = document.getElementById('loginEmail').value;
        const password = document.getElementById('loginPassword').value;
        const data = await api('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ email, password })
        });
        currentUser = data.user;
        closeAuthModal();
        showToast('Welcome back, ' + currentUser.name + '!');
        await loadSession();
      } catch (e) {
        showToast(e.message, true);
      }
    }

    async function registerUser() {
      try {
        const name = document.getElementById('regName').value;
        const email = document.getElementById('regEmail').value;
        const password = document.getElementById('regPassword').value;
        const data = await api('/api/auth/register', {
          method: 'POST',
          body: JSON.stringify({ name, email, password })
        });
        currentUser = data.user;
        closeAuthModal();
        showToast('Account created! Welcome, ' + currentUser.name + '.');
        await loadSession();
      } catch (e) {
        showToast(e.message, true);
      }
    }

    async function logout() {
      await api('/api/auth/logout', { method: 'POST' });
      currentUser = null;
      showToast('Logged out successfully.');
      await loadSession();
    }

    async function loadProducts() {
      const data = await api('/api/products');
      allProducts = data.products;
      renderCategoryTabs();
      renderProducts();
    }

    function renderCategoryTabs() {
      const categories = ['All', ...new Set(allProducts.map(p => p.category))];
      document.getElementById('catTabs').innerHTML = categories.map(cat => `
        <button class="cat-tab ${cat === selectedCategory ? 'active' : ''}" onclick="selectCategory('${esc(cat)}')">
          ${esc(cat)}
        </button>
      `).join('');
    }

    function selectCategory(cat) {
      selectedCategory = cat;
      renderCategoryTabs();
      renderProducts();
    }

    function resetFilters() {
      selectedCategory = 'All';
      document.getElementById('searchInput').value = '';
      document.getElementById('sortSelect').value = 'featured';
      renderCategoryTabs();
      renderProducts();
    }

    function renderProducts() {
      const q = document.getElementById('searchInput').value.trim().toLowerCase();
      const sort = document.getElementById('sortSelect').value;

      let list = allProducts.filter(p => {
        const matchCat = selectedCategory === 'All' || p.category === selectedCategory;
        const matchText = !q || p.name.toLowerCase().includes(q)
          || p.brand.toLowerCase().includes(q)
          || p.category.toLowerCase().includes(q);
        return matchCat && matchText;
      });

      if (sort === 'low') list.sort((a, b) => a.price - b.price);
      else if (sort === 'high') list.sort((a, b) => b.price - a.price);
      else if (sort === 'rating') list.sort((a, b) => b.rating - a.rating);

      document.getElementById('catalogHeading').textContent =
        selectedCategory === 'All' ? 'Top Deals For You' : selectedCategory + ' Store';
      document.getElementById('productCount').textContent = list.length + ' products';

      const grid = document.getElementById('productGrid');
      if (!list.length) {
        grid.innerHTML = '<p style="color:var(--muted);">No matching products found.</p>';
        return;
      }

      grid.innerHTML = list.map(p => `
        <div class="p-card">
          <div>
            <div class="p-img-box" onclick="openProductDetail(${p.id})">
              <img src="${esc(p.imageUrl)}" alt="${esc(p.name)}" />
            </div>
            <div class="p-brand">${esc(p.brand)}</div>
            <div class="p-name" onclick="openProductDetail(${p.id})">${esc(p.name)}</div>
            <div class="rating-row">
              <span class="rating-badge">${p.rating} ★</span>
              <span style="color:var(--muted);">(${p.reviewsCount.toLocaleString()})</span>
            </div>
            <div class="price-row">
              <span class="price-now">₹${p.price.toLocaleString()}</span>
              <span class="price-mrp">₹${p.mrp.toLocaleString()}</span>
              <span class="price-off">${p.discountPct}% off</span>
            </div>
            <div class="delivery-tag">${p.stock > 0 ? 'Free delivery · ' + p.stock + ' left' : 'Out of stock'}</div>
          </div>
          <div class="card-btns">
            <button class="btn-cart" onclick="updateCart(${p.id}, 1)" ${p.stock < 1 ? 'disabled' : ''}>ADD TO CART</button>
            <button class="btn-buy" onclick="buyNow(${p.id})" ${p.stock < 1 ? 'disabled' : ''}>BUY NOW</button>
          </div>
        </div>
      `).join('');
    }

    async function openProductDetail(id) {
      try {
        const { product: p } = await api('/api/products/' + id);
        const points = p.highlights.split('|').map(s => `<li>${esc(s.trim())}</li>`).join('');
        document.getElementById('productModalContent').innerHTML = `
          <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:14px;">
            <span style="font-size:0.82rem; color:var(--muted);">${esc(p.category)} &rsaquo; ${esc(p.brand)}</span>
            <button onclick="closeProductModal()" style="border:none; background:none; font-size:1.2rem; cursor:pointer;">✕</button>
          </div>
          <div class="detail-grid">
            <div>
              <img src="${esc(p.imageUrl)}" alt="${esc(p.name)}" style="width:100%; border-radius:4px; border:1px solid #eee;" />
            </div>
            <div>
              <h3 style="margin-bottom:8px; line-height:1.35;">${esc(p.name)}</h3>
              <div class="rating-row">
                <span class="rating-badge">${p.rating} ★</span>
                <span style="color:var(--muted);">${p.reviewsCount.toLocaleString()} Ratings & Reviews</span>
              </div>
              <div class="price-row" style="margin:10px 0;">
                <span class="price-now" style="font-size:1.35rem;">₹${p.price.toLocaleString()}</span>
                <span class="price-mrp">₹${p.mrp.toLocaleString()}</span>
                <span class="price-off">${p.discountPct}% off</span>
              </div>
              <p style="font-size:0.88rem; color:#424242; line-height:1.5; margin-bottom:12px;">${esc(p.description)}</p>
              <strong style="font-size:0.88rem;">Highlights:</strong>
              <ul style="margin:6px 0 16px 18px; font-size:0.86rem; line-height:1.6; color:#333;">${points}</ul>
              <div class="card-btns">
                <button class="btn-cart" onclick="updateCart(${p.id}, 1); closeProductModal();">ADD TO CART</button>
                <button class="btn-buy" onclick="buyNow(${p.id}); closeProductModal();">BUY NOW</button>
              </div>
            </div>
          </div>
        `;
        document.getElementById('productModal').classList.add('open');
      } catch (e) {
        showToast(e.message, true);
      }
    }

    async function updateCart(productId, delta) {
      if (!currentUser) {
        openAuthModal();
        showToast('Please login first to add items to your cart.', true);
        return;
      }
      try {
        await api('/api/cart', {
          method: 'POST',
          body: JSON.stringify({ productId, delta })
        });
        if (delta > 0) showToast('Item added to your Vikas Thakur Cart!');
        await loadCart();
      } catch (e) {
        showToast(e.message, true);
      }
    }

    async function buyNow(productId) {
      if (!currentUser) {
        openAuthModal();
        showToast('Please login first to continue.', true);
        return;
      }
      await updateCart(productId, 1);
      document.getElementById('cartContainer').scrollIntoView({ behavior: 'smooth' });
    }

    async function removeItem(productId) {
      try {
        await api('/api/cart?productId=' + productId, { method: 'DELETE' });
        await loadCart();
      } catch (e) {
        showToast(e.message, true);
      }
    }

    async function loadCart() {
      const cart = await api('/api/cart');
      document.getElementById('cartHeaderCount').textContent = cart.totalItems + ' items';
      const box = document.getElementById('cartContainer');

      if (!cart.items.length) {
        box.innerHTML = '<p style="color:var(--muted); font-size:0.9rem;">Your cart is empty! Add items from the store.</p>';
        return;
      }

      box.innerHTML = cart.items.map(item => `
        <div class="cart-row">
          <img src="${esc(item.imageUrl)}" alt="${esc(item.name)}" />
          <div style="flex:1;">
            <div style="font-size:0.88rem; font-weight:600;">${esc(item.name)}</div>
            <div style="font-size:0.78rem; color:var(--muted);">${esc(item.brand)}</div>
            <div style="margin-top:4px; font-weight:700;">₹${item.lineTotal.toLocaleString()}
              <span style="font-size:0.78rem; color:var(--muted); font-weight:400;">(₹${item.price.toLocaleString()} each)</span>
            </div>
            <div class="qty-controls">
              <button class="qty-btn" onclick="updateCart(${item.productId}, -1)">-</button>
              <span style="font-weight:700; font-size:0.88rem;">${item.quantity}</span>
              <button class="qty-btn" onclick="updateCart(${item.productId}, 1)">+</button>
              <button onclick="removeItem(${item.productId})" style="margin-left:auto; border:none; background:none; color:#d32f2f; font-size:0.78rem; font-weight:700; cursor:pointer;">REMOVE</button>
            </div>
          </div>
        </div>
      `).join('') + `
        <div class="price-table">
          <div class="price-line"><span>Price (${cart.totalItems} items)</span><span>₹${cart.totalMrp.toLocaleString()}</span></div>
          <div class="price-line" style="color:var(--fk-green);"><span>Product Discount</span><span>− ₹${cart.totalDiscount.toLocaleString()}</span></div>
          <div class="price-line" style="color:var(--fk-green);"><span>Delivery Charges</span><span>FREE</span></div>
          <div class="price-total"><span>Total Payable</span><span>₹${cart.totalAmount.toLocaleString()}</span></div>
        </div>

        <div class="checkout-form">
          <input id="orderAddress" type="text" placeholder="Delivery Address (House No, City, PIN)" />
          <input id="orderCoupon" type="text" placeholder="Promo Code (Try: FLIP10)" />
          <select id="orderPayment">
            <option value="UPI (GPay / PhonePe)">UPI (GPay / PhonePe)</option>
            <option value="Credit / Debit Card">Credit / Debit Card</option>
            <option value="Cash on Delivery">Cash on Delivery</option>
          </select>
          <button class="btn-place-order" onclick="placeOrder()">PLACE ORDER</button>
        </div>
      `;
    }

    async function placeOrder() {
      try {
        const address = document.getElementById('orderAddress').value;
        const coupon = document.getElementById('orderCoupon').value;
        const paymentMethod = document.getElementById('orderPayment').value;

        const { order } = await api('/api/orders', {
          method: 'POST',
          body: JSON.stringify({ address, coupon, paymentMethod })
        });
        showToast('Order #' + order.id + ' confirmed! Total paid: ₹' + order.totalAmount.toLocaleString());
        await Promise.all([loadProducts(), loadCart(), loadOrders()]);
      } catch (e) {
        showToast(e.message, true);
      }
    }

    async function loadOrders() {
      const { orders } = await api('/api/orders');
      const box = document.getElementById('orderList');
      if (!orders.length) {
        box.innerHTML = '<p style="color:var(--muted); font-size:0.9rem;">No orders placed yet.</p>';
        return;
      }
      box.innerHTML = orders.map(o => `
        <div class="order-card">
          <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:6px; margin-bottom:6px;">
            <strong>Order #${o.id}</strong>
            <span style="color:var(--fk-green); font-weight:700; font-size:0.85rem;">
              <span class="status-dot"></span>${esc(o.status)}
            </span>
          </div>
          <div style="font-size:0.82rem; color:var(--muted); margin-bottom:6px;">
            ${esc(o.createdAt)} · ${esc(o.paymentMethod)}
          </div>
          <div style="font-size:0.84rem; margin-bottom:6px;"><strong>Deliver to:</strong> ${esc(o.address)}</div>
          <ul style="padding-left:18px; font-size:0.86rem; margin-bottom:8px;">
            ${o.items.map(i => `<li>${esc(i.productName)} × ${i.quantity} — ₹${(i.unitPrice * i.quantity).toLocaleString()}</li>`).join('')}
          </ul>
          <div style="font-size:0.9rem; font-weight:700;">
            Paid: ₹${o.totalAmount.toLocaleString()}
            ${o.discount > 0 ? `<span style="color:var(--fk-green); font-size:0.8rem;">(Saved extra ₹${o.discount.toLocaleString()} with coupon)</span>` : ''}
          </div>
        </div>
      `).join('');
    }

    function esc(str) {
      return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
    }

    (async function init() {
      await loadProducts();
      await loadSession();
    })();
  </script>
</body>
</html>
""";
    }
}