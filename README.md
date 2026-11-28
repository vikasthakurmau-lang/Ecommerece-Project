# E-commerce Store (Java)

A simple e-commerce web application with a Java HTTP server and a built-in browser interface.

## Features
- Product catalogue (100 products)
- User registration and login
- Shopping cart
- Checkout and order history
- JSON API endpoints

## Requirements
- JDK 17 or newer (the source uses Java text blocks)
- No external libraries are required

## Run on Windows
1. Open this folder in VS Code.
2. Open Terminal in this folder.
3. Compile:
   ```powershell
   javac StoreServer.java
   ```
4. Run:
   ```powershell
   java StoreServer
   ```
5. Open `http://localhost:8080` in your browser.

## Important limitations
- User, cart, and order data are stored in memory and reset when the server stops.
- This version does not use MySQL or another persistent database.
- Use demo/test data only. Do not use real customer information or passwords.
- This is a learning/demo project, not a production-ready payment system.
