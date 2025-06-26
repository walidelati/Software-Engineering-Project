# Software Engineering Project - 2024-2025

<p align="center">
  <img src="src/main/resources/Images/galaxy_trucker_cover.jpg" alt="Galaxy Trucker Cover" width="400"/>
</p>


Digital implementation of the board game [Galaxy Trucker](https://www.craniocreations.it/prodotto/galaxy-trucker).  
This project is developed as the **final assignment** for the Software Engineering course at Politecnico di Milano.

The application is a terminal-based multiplayer game that allows from 1 to 4 players to connect over a TCP/IP network.  
Gameplay includes a real-time ship construction phase followed by a flight phase full of random space events.  
The implementation follows standard software design principles and separates logic and networking cleanly.

---

## 📄 Documentation

### UML

UML diagrams: 🛠️

### JavaDoc

Documentation: 🛠️

### Unit Tests

Unit tests target the most critical parts of the model logic, such as ship validation, event resolution and cargo handling.  
JUnit test files are available in: `src/test/java/it.polimi.galaxy_trucker`

---

## 🔧 Tools Used

| Tool/Library  | Description              |
|---------------|--------------------------|
| __Maven__     | Build automation         |
| __JUnit 5__   | Unit testing framework   |
| __Gson__      | JSON parsing             |
| __Jackson__   | Alternative JSON parser  |

> _Note: JavaFX was **not** used. Only a terminal-based interface (TUI) is implemented._

---

## ✅ Project Features

| Feature                            | Status |
|------------------------------------|--------|
| Full implementation of rules       | ✅      |
| Ship construction                  | ✅      |
| Flight phase with event deck       | ✅      |
| Multiplayer over TCP/IP            | 🛠️      |
| TUI interface                      | 🛠️      |
| GUI                                | ❌      |
| Advanced feature: Test Flight Mode | ✅      |

---
