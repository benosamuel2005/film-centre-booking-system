# 🎬 Film Centre Booking and Management System

A full-stack web application designed to manage film centres, cinema screenings, studio rentals, equipment rentals, memberships and customer reservations through a centralised digital platform.

Developed as part of my **BSc (Honours) in Computing at Dublin Business School, Ireland**.

---

## 📌 Project Overview

The Film Centre Booking and Management System provides an integrated platform connecting customers, film centres, venue owners and administrators.

The application combines reservation management, membership services, payment processing, customer accounts and venue management within a database-driven web application.

## 🚀 Key Features

### Cinema Booking
- Browse films and available screenings.
- Explore multiple cinema venues.
- Interactive seat selection.
- Ticket reservations and booking confirmation.
- Booking expiration and cancellation management.
- Digital invoices.

### Studio and Room Rentals
- Browse available production studios.
- Hourly and daily rental options.
- Date and time selection.
- Availability and capacity validation.
- Rental reservations and management.

### Equipment Rentals
- Browse filmmaking and production equipment.
- Equipment categorisation.
- Quantity and availability management.
- Hourly and daily rental options.
- Equipment collection and return management.
- Overdue rental tracking.

### Membership Management
- Platform-wide and venue-specific membership plans.
- Monthly and annual subscription options.
- Membership activation and expiration management.
- Service-specific membership discounts.
- Membership payment and invoice management.

### Customer Account Management
- Customer registration and authentication.
- Secure password hashing.
- Personalised customer dashboard.
- Booking and rental history.
- Membership management.
- Customer profile management.

### Venue and Administration Management
- Multi-venue management.
- Role-based access control.
- Venue owner management features.
- Reservation and equipment management.
- Administrative management functionality.

### Payment and Invoice Management
- Simulated debit and credit card payments.
- Payment status tracking.
- Digital invoice generation.
- Cancellation and refund workflows.

**Note:** Payment processing is simulated for academic demonstration purposes.

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend application development |
| Spring Boot | Application framework |
| Spring MVC | Web controllers and request handling |
| Spring Security | Authentication and authorisation |
| Spring Data JPA | Database access |
| Hibernate | Object-relational mapping |
| PostgreSQL | Relational database |
| Thymeleaf | Dynamic frontend templates |
| HTML5 | Website structure |
| CSS3 | Styling and responsive design |
| JavaScript | Interactive functionality |
| Bootstrap 5 | Responsive user interface |
| Maven | Dependency and build management |
| Git and GitHub | Version control |
| IntelliJ IDEA | Development environment |
| pgAdmin 4 | Database administration |

---

## 🏗️ System Architecture

The application follows a layered architecture to separate responsibilities and improve maintainability.

- **Presentation Layer:** Thymeleaf, HTML, CSS, JavaScript and Bootstrap.
- **Controller Layer:** Spring MVC controllers.
- **Service Layer:** Business logic and application workflows.
- **Repository Layer:** Spring Data JPA.
- **Model Layer:** Java entities and database relationships.
- **Database Layer:** PostgreSQL.
- **Security Layer:** Spring Security and role-based access control.

## 🗄️ Database Design

The relational database supports interconnected application entities, including:

- Customers
- Venue owners
- Venues
- Rooms
- Room types
- Movies
- Event sessions
- Seats
- Seat reservations
- Bookings
- Studios
- Room rentals
- Equipment
- Equipment categories
- Equipment rentals
- Membership plans
- Subscriptions
- Invoices
- Payments
- Payment methods
- Audit logs

The database uses entity relationships, primary keys and foreign keys to maintain structured application data.

---

## 📂 Project Structure

```text
film-centre-booking-system/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── ie/dbs/filmstudiobooking/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── model/
│   │   │       ├── repository/
│   │   │       └── service/
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   └── images/
│   │       ├── templates/
│   │       └── application.properties
│   └── test/
├── .mvn/
├── .gitignore
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

---

## ⚙️ Installation and Setup

### Prerequisites

- Java Development Kit 21
- PostgreSQL
- Git
- IntelliJ IDEA or another Java-compatible IDE

### 1. Clone the repository

```bash
git clone https://github.com/benosamuel2005/film-centre-booking-system.git
cd film-centre-booking-system
```

### 2. Configure PostgreSQL

Create a PostgreSQL database named:

```text
filmstudiobooking
```

Update the database connection settings in:

```text
src/main/resources/application.properties
```

Ensure the database port and username match your local PostgreSQL configuration.

### 3. Configure the database password

Set an environment variable named:

```text
DB_PASSWORD
```

The application reads the database password using:

```properties
spring.datasource.password=${DB_PASSWORD}
```

Database credentials should never be committed to the repository.

### 4. Run the application

Open the project in IntelliJ IDEA and run:

```text
FilmstudiobookingApplication.java
```

Alternatively, on macOS or Linux:

```bash
./mvnw spring-boot:run
```

Ensure the required environment variable is available to the application before starting it.

### 5. Access the website

Once the application has started successfully, open:

```text
http://localhost:8080
```

Some application features require appropriate reference and sample data to be available in PostgreSQL.

---

## 🔐 Security and Data Management

- Spring Security authentication.
- BCrypt password hashing.
- Role-based access control.
- Environment-based database credentials.
- Server-side input validation.
- Reservation ownership checks.
- Booking expiration management.
- Database transaction management.
- Git exclusion rules for sensitive local configuration files.

---

## 📈 Project Outcomes

Through the development of this project, I gained practical experience in:

- Full-stack web application development.
- Object-oriented programming using Java.
- Relational database design and management.
- Backend business logic implementation.
- Responsive UI/UX design.
- Authentication and authorisation.
- Reservation and payment workflow development.
- Debugging and application testing.
- Git-based version control.
- Software architecture and system integration.

## 🔮 Future Enhancements

- Cloud deployment and public website hosting.
- Real payment gateway integration.
- Automated email notifications.
- Advanced reporting and analytics.
- Enhanced administrative dashboards.
- Additional automated testing.
- Further security and performance improvements.

## 📊 Project Status

**Academic development project — active development and testing.**

The repository contains the current application implementation. Further testing, deployment and feature refinement are ongoing.

## 🎓 Academic Information

- **Institution:** Dublin Business School, Ireland
- **Programme:** BSc (Honours) in Computing
- **Project:** Film Centre Booking and Management System
- **Project Type:** Full-Stack Web Application

## 👨‍💻 Author

**Beno Samuel**

BSc (Honours) in Computing  
Dublin Business School, Ireland

[GitHub Profile](https://github.com/benosamuel2005)

---

*Developed for academic learning, practical software development and professional portfolio demonstration.*
