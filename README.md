# Bank Account Management System

A small console application for learning Java, JDBC, MySQL, OOP, and database
transactions. It supports customers, accounts, deposits, withdrawals, transfers,
balance checks, and transaction history.

## Requirements

- Java 17 or newer
- MySQL 8+ or MariaDB
- MySQL Connector/J (the JDBC driver)

## Set up the database

Log in to MySQL and run the schema:

```bash
mysql -u root -p < database/schema.sql
```

The application uses these defaults:

```text
URL:      jdbc:mysql://localhost:3306/bank_db
User:     root
Password: password
```

Override them when your local settings are different:

```bash
export BANK_DB_URL='jdbc:mysql://localhost:3306/bank_db'
export BANK_DB_USER='root'
export BANK_DB_PASSWORD='your-password'
```

## Compile and run

Download MySQL Connector/J and set `MYSQL_CONNECTOR_JAR` to its `.jar` file.
Then run:

```bash
export MYSQL_CONNECTOR_JAR='/path/to/mysql-connector-j.jar'
./run.sh
```

## Test

The normal test command always compiles every source and test file:

```bash
./test.sh
```

For the database integration test, create a separate `bank_test` database so
test data can safely be deleted:

```bash
sed 's/bank_db/bank_test/g' database/schema.sql | mysql -u root -p

export BANK_DB_URL='jdbc:mysql://localhost:3306/bank_test'
export BANK_DB_USER='root'
export BANK_DB_PASSWORD='your-password'
export MYSQL_CONNECTOR_JAR='/path/to/mysql-connector-j.jar'
RUN_INTEGRATION_TESTS=1 ./test.sh
```

See [implementation.md](implementation.md) for a beginner-friendly tour of the code.
