Instamart Mesh Load Balancer – Stress Simulation System

1. Project Overview

Instamart Mesh Load Balancer is a Java Swing-based real-time stress simulation system that models how multiple store clusters handle incoming orders under heavy load conditions.

The system simulates continuous order inflow, worker processing delays, intelligent order rerouting, stress detection, and real-time dashboard visualization. This project demonstrates practical implementation of concurrency, load balancing, scheduling, and UI synchronization concepts.

2. Features

Multi-store cluster simulation

Real-time order routing

Automatic rerouting when a store becomes stressed

Stress visualization through dynamic UI color changes

Maximum capacity detection and critical state handling

Worker state tracking (Busy, Idle, Offline)

Live routing logs with timestamps

Scheduled task execution using thread pools

3. System Architecture

The system consists of three main components:

3.1 Order

Represents a customer order with a unique ID.

3.2 Worker

Represents a store employee responsible for processing orders.
Each worker maintains:

Login status

Busy/Idle state

Total orders handled

3.3 Store

Represents a store in the cluster.
Each store maintains:

Backlog queue (ConcurrentLinkedQueue)

Stress threshold

Maximum capacity

Assigned workers

UI dashboard panel


4. Store Cluster Configuration

The system simulates three stores:

Mugalivakkam

Manapakkam

Virugampakkam

Each store has:

Defined stress threshold

Maximum backlog capacity

Dedicated workers

Independent processing scheduler

5. Core Logic

5.1 Order Generation

Orders are generated at fixed intervals using ScheduledExecutorService.
A higher probability of routing to Mugalivakkam is used to intentionally trigger stress conditions.

5.2 Order Processing

Workers process one order at a time.

Each order takes approximately 4 seconds to complete.

Processing is handled asynchronously using scheduled thread pools.

5.3 Stress Detection

When:

backlog >= stressThreshold

Then:

Store background changes to red.

Status updates to “STRESSED – REROUTING”.

New incoming orders are redirected to less loaded stores.

5.4 Critical Condition

When:

backlog >= maxCapacity

Then:

Status updates to “CRITICAL – MAX CAPACITY”.

Orders may be rejected if the entire cluster is overloaded.

6. Technologies Used


Java

Java Swing

ScheduledExecutorService

ConcurrentLinkedQueue

AtomicInteger

Multithreading and Concurrency APIs

7. Project Structure

com.instamart.simulation
│
├── Order.java
├── Worker.java
├── Store.java
└── InstamartSystem.java
8. How to Run the Project
Requirements

Java JDK 8 or higher

Any Java IDE (IntelliJ IDEA, Eclipse, VS Code)

Steps

Open the project in your IDE.

Navigate to InstamartSystem.java.

Run the main() method.

Observe the real-time stress simulation dashboard.

9. Learning Outcomes


This project demonstrates:

Load balancing strategies

Cluster-based request routing

Thread scheduling and execution

Concurrent data structure usage

UI synchronization using SwingUtilities.invokeLater

Stress visualization in distributed system simulation

10. Future Enhancements

Database integration (MySQL or PostgreSQL)

REST API-based distributed version

Real-time analytics dashboard

Containerized deployment using Docker

Microservices-based architecture

Machine learning-based predictive routing

Author

Arun K
Computer Science Engineering
