# Library Management System

A menu-driven Java console application for managing a small library. It supports a book catalog, member registration, book loans and returns, and persistent local storage.

## Requirements

- Java 8 or later

## Compile and run

From the workspace root (`E:\day 3`), run:

```powershell
javac -d . Mini_Project\library.java
java Mini_Project.library
```

The application creates `library-data\library-data.txt` in the current working directory and loads saved books, members, and active loans on startup. Changes are saved automatically.

## Features

- Add and list borrowable books and non-borrowable reference books
- Search books by ID, title, or author
- Register student and faculty members
- Check out and return books
- View active and overdue loans
- Apply different borrowing limits and loan periods:
  - Students: up to 3 books for 14 days
  - Faculty: up to 10 books for 30 days
- Assign IDs to new books and members automatically

## OOP and collections

- **Encapsulation:** domain data is kept in private fields.
- **Abstraction:** `LibraryItem` and `Member` define shared behavior.
- **Inheritance:** `Book` and member types extend their respective base classes; `ReferenceBook` extends `Book`.
- **Polymorphism:** book availability and member loan policies vary by concrete type.
- **Collections:** `HashMap` stores books, members, and active loans; lists support sorted display and search results.

## Data storage

The application uses Java file I/O to save records locally. The data file is created automatically when the first change is saved. Keep it if you want to retain the catalog and active loans between runs.
