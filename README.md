
# Spring React E-Commerce – Backend

A full-stack e-commerce application backend built with **Spring Boot, Spring Security, JWT Authentication, and PostgreSQL**. This project provides REST APIs for customer shopping, seller operations, and administrative management.

The backend is designed to support a complete e-commerce workflow, including user authentication, product and category management, shopping carts, address management, order processing, payment integration, seller dashboards, and admin analytics.

## 🚀 Project Overview

This repository contains the backend application for the Spring React E-Commerce project.

- **Backend Repository:** [spring-react-ecommerce](https://github.com/SagarKamble45/spring-react-ecommerce)
- **Frontend Repository:** [spring-boot-ecommerce-frontend](https://github.com/SagarKamble45/spring-boot-ecommerce-frontend)

### Key Highlights

- RESTful APIs built using Spring Boot.
- Secure authentication and authorization using Spring Security and JWT.
- Role-based access for Admin, Seller, and Customer.
- PostgreSQL database integration using Spring Data JPA and Hibernate.
- Online payment integration with Stripe and Razorpay.
- Product, category, cart, address, and order management.
- Seller dashboard with sales analytics and order fulfillment.
- Admin dashboard with business analytics and management features.
- Backend deployed using AWS Elastic Beanstalk with PostgreSQL hosted on AWS RDS.

---

## ✨ Features

### 👤 Customer Features

- Customer registration and login.
- Secure authentication using JWT.
- Browse products and categories.
- Search products using keywords.
- Add products to the shopping cart.
- Update product quantities and remove cart items.
- Manage delivery addresses.
- Place orders through the checkout process.
- Online payment using Stripe and Razorpay.
- View order history and order details.
- Track order and item fulfillment statuses.
- Manage customer profile and change password.

### 🏪 Seller Features

- Seller account management.
- Seller-specific product management.
- Add, update, and delete products.
- Upload and update product images.
- View seller orders and order details.
- Update order item fulfillment statuses.
- Seller dashboard with business statistics.
- Sales analytics and date-range filtering.
- View top-performing products and fulfillment statistics.

### 🛠️ Admin Features

- Admin authentication and authorization.
- Admin dashboard with sales analytics.
- Category management.
- Product management.
- Customer management.
- Seller management.
- Order management and status updates.
- View recent products and orders.
- Customer and seller statistics.
- Category statistics and distribution.
- Sales summary and application analytics.

---

## 🧰 Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Programming language |
| Spring Boot 4.0.5 | Backend framework |
| Spring Web | REST API development |
| Spring Data JPA | Database operations |
| Hibernate | ORM |
| Spring Security | Authentication and authorization |
| JWT (JJWT) | Token-based authentication |
| PostgreSQL | Relational database |
| Maven | Dependency management and build tool |
| Stripe Java SDK | Stripe payment integration |
| Razorpay Java SDK | Razorpay payment integration |
| Lombok | Boilerplate code reduction |
| ModelMapper | Object mapping |
| Jakarta Validation | Request validation |
| Spring Boot Actuator | Application monitoring |
| JUnit & Spring Security Test | Testing |

---

## 🏗️ Application Architecture

The application follows a layered architecture to separate responsibilities and improve maintainability.

```text
React Frontend
      |
      | HTTP Requests / REST APIs
      v
Spring Boot Backend
      |
      |---- Controller Layer
      |       Handles incoming HTTP requests
      |
      |---- Service Layer
      |       Contains business logic
      |
      |---- Repository Layer
      |       Handles database operations
      |
      |---- Model / Entity Layer
      |       Defines database entities
      |
      |---- Security Layer
      |       Handles JWT authentication
      |       and role-based authorization
      |
      v
PostgreSQL Database

External Integrations:
      |
      |---- Stripe
      |
      |---- Razorpay
```

---

## 📁 Project Structure

```text
spring-react-ecommerce/
│
├── .mvn/
│   └── wrapper/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── sagark/
│   │   │           └── ecommerce/
│   │   │               └── project/
│   │   │                   │
│   │   │                   ├── config/
│   │   │                   ├── Controller/
│   │   │                   ├── exceptions/
│   │   │                   ├── model/
│   │   │                   ├── paylod/
│   │   │                   ├── repositories/
│   │   │                   ├── security/
│   │   │                   ├── service/
│   │   │                   ├── util/
│   │   │                   │
│   │   │                   └── SbEcomApplication.java
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/
│
├── .gitignore
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

---

## ⚙️ Getting Started

Follow these steps to run the backend application locally.

### Prerequisites

Make sure you have installed:

- Java JDK 25
- PostgreSQL
- Git
- IntelliJ IDEA / Eclipse / VS Code (recommended)

### 1. Clone the Repository

```bash
git clone https://github.com/SagarKamble45/spring-react-ecommerce.git
```

Navigate to the project directory:

```bash
cd spring-react-ecommerce
```

### 2. Configure PostgreSQL

Create a PostgreSQL database:

```sql
CREATE DATABASE ecommerce;
```

Make sure PostgreSQL is running and note your database username and password.

### 3. Configure Environment Variables

The application requires database credentials, a JWT signing secret, and payment gateway credentials.

Configure the following environment variables before starting the application:

```properties
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ecommerce
SPRING_DATASOURCE_USERNAME=your_database_username
SPRING_DATASOURCE_PASSWORD=your_database_password

SPRING_APP_JWTSECRET=replace_with_a_long_random_secret
SPRING_APP_JWTEXPIRATIONMS=3600000
SPRING_APP_JWTCOOKIENAME=springBootEcom

RAZORPAY_KEY_ID=your_razorpay_key_id
RAZORPAY_KEY_SECRET=your_razorpay_key_secret

STRIPE_SECRET_KEY=your_stripe_secret_key
```

**Important:**

- Replace all placeholder values with your own configuration.
- Never commit database passwords, JWT secrets, or payment gateway credentials to GitHub.
- Use Stripe and Razorpay test credentials for local development.
- Ensure the environment variable names match the configuration placeholders used in `application.properties`.

### 4. Build the Application

On Windows:

```bash
mvnw.cmd clean install
```

On macOS/Linux:

```bash
./mvnw clean install
```

Alternatively, if Maven is installed globally:

```bash
mvn clean install
```

### 5. Run the Application

On Windows:

```bash
mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
./mvnw spring-boot:run
```

The backend application will start at:

```text
http://localhost:8080
```

---

## 🔗 API Overview

All APIs use the `/api` base path.

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/signup` | Register a new user |
| POST | `/api/auth/signin` | Authenticate user |
| GET | `/api/auth/user` | Get authenticated user |
| GET | `/api/auth/username` | Get authenticated username |
| POST | `/api/auth/signout` | Sign out user |

### Product & Category

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/public/products` | Get all public products |
| GET | `/api/public/categories` | Get all categories |
| GET | `/api/public/products/keyword/{keyword}` | Search products |
| GET | `/api/public/categories/{categoryId}/products` | Get products by category |
| POST | `/api/admin/categories/{categoryId}/product` | Add product to category |
| GET | `/api/admin/products` | Get products for admin |
| GET | `/api/seller/products` | Get seller products |

### Cart

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/cart/create` | Create user cart |
| GET | `/api/carts/users/cart` | Get authenticated user's cart |
| POST | `/api/carts/products/{productId}/quantity/{quantity}` | Add product to cart |
| PUT | `/api/cart/products/{productId}/quantity/{operation}` | Update product quantity |
| DELETE | `/api/carts/{cartId}/product/{productId}` | Remove product from cart |

### Address

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/addresses` | Add address |
| GET | `/api/addresses` | Get addresses |
| GET | `/api/users/addresses` | Get user addresses |
| GET | `/api/addresses/{addressId}` | Get address by ID |
| PUT | `/api/addresses/{addressId}` | Update address |
| DELETE | `/api/addresses/{addressId}` | Delete address |

### Orders & Payments

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/order/users/payments/{paymentMethod}` | Place order / process payment |
| GET | `/api/user/orders` | Get customer orders |
| GET | `/api/admin/orders` | Get admin orders |
| PUT | `/api/admin/orders/{orderId}/status` | Update order status |
| POST | `/api/payments/razorpay/orders` | Create Razorpay order |
| GET | `/api/payments/razorpay/payments/{paymentId}` | Verify or retrieve Razorpay payment |
| POST | `/api/payments/stripe/client-secret` | Create Stripe payment intent client secret |

### Seller Dashboard

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/seller/dashboard` | Get seller dashboard data |
| GET | `/api/seller/analytics` | Get seller analytics |
| GET | `/api/seller/orders` | Get seller orders |
| GET | `/api/seller/orders/{orderId}` | Get seller order details |
| PATCH | `/api/seller/orders/items/{orderItemId}/status` | Update item fulfillment status |

### Admin Dashboard

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/admin/app/analytics` | Get application analytics |
| GET | `/api/admin/app/sales_summary` | Get sales summary |
| GET | `/api/admin/customers` | Get customers |
| GET | `/api/admin/sellers` | Get sellers |
| GET | `/api/admin/orders` | Get orders |
| GET | `/api/admin/productStats` | Get product statistics |
| GET | `/api/admin/categoryStats` | Get category statistics |

*Note: This is a selection of the available endpoints. Some endpoints require authentication and specific user roles. Refer to the controller classes for complete request and response details.*

---

## 💳 Payment Integration

The application supports two online payment gateways.

### Stripe

- Creates a Stripe PaymentIntent.
- Returns the client secret to the frontend.
- Allows the frontend to complete payment using Stripe.
- Verifies payment during order processing.

### Razorpay

- Creates a Razorpay order.
- Integrates with the Razorpay Checkout flow.
- Verifies payment details and signature on the backend.
- Validates the expected payment amount before completing the order.

**Security:** Payment gateway secret keys must remain on the backend and should always be configured through environment variables.

---

## ☁️ Deployment

The backend application has been deployed using AWS services.

| Service | Purpose |
|---|---|
| AWS Elastic Beanstalk | Backend application deployment |
| AWS RDS (PostgreSQL) | Managed relational database |
| Environment Variables | Application and secret configuration |

The production configuration should be maintained separately from local development settings.

---

## 🧪 Testing

The project includes Spring Boot and Spring Security testing dependencies.

You can run the test suite using:

**Windows:**

```bash
mvnw.cmd test
```

**macOS/Linux:**

```bash
./mvnw test
```

API endpoints can also be tested using Postman or another REST API client.

---

## 🔐 Security Considerations

- JWT-based authentication.
- Role-based authorization for Admin, Seller, and Customer.
- Password handling through Spring Security.
- Protected endpoints for user-specific operations.
- Backend-side payment verification.
- Environment-based configuration for sensitive credentials.

Never expose database passwords, JWT signing secrets, or payment gateway secret keys in source control.

---

## 🖥️ Frontend Application

The frontend is maintained in a separate repository.

**Frontend GitHub Repository:**

[Spring Boot E-Commerce Frontend](https://github.com/SagarKamble45/spring-boot-ecommerce-frontend)

The React frontend communicates with this backend through REST APIs using Axios.

---

## 👨‍💻 Author

**Sagar Kamble**

GitHub: [SagarKamble45](https://github.com/SagarKamble45)

---

## ⭐ Support

If you find this project useful or interesting, consider giving the repository a ⭐ on GitHub.

Feedback and suggestions are always welcome!
