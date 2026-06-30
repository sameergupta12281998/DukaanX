# Build a Production Ready SaaS Shop Management System Backend

## Objective

Build a complete production-ready backend for a SaaS Shop Management System using Java Spring Boot.

The software is designed for small and medium Indian businesses such as:

* Garment Shops
* Kirana Shops
* Mobile Shops
* Hardware Shops
* Cosmetic Shops
* Medical Shops

The application must be simple, scalable, secure and easy to maintain.

Do not over-engineer the application.

The application should follow enterprise coding standards.

---

# Technology Stack

Use latest stable versions.

Java 21

Spring Boot 3.x

Spring Security

JWT Authentication

Spring Data JPA

Hibernate

PostgreSQL

Flyway Migration

Redis

Docker

Docker Compose

Swagger / OpenAPI

MapStruct

Lombok

JUnit 5

Mockito

Maven

Spring Validation

Spring Boot Actuator

SLF4J Logging

---

# Architecture

Follow Modular Monolith Architecture.

Do NOT use Microservices.

Organize project by feature.

Example

auth

admin

shop

subscription

billing

inventory

customer

purchase

expense

dashboard

reports

payment

notification

common

security

config

audit

Every module must contain

controller

service

serviceImpl

repository

entity

dto

mapper

exception

validator

specification

---

# Roles

Only two roles exist.

ADMIN

SHOP_OWNER

Do not create Employee Role.

Do not create Manager Role.

Do not create Accountant Role.

No Role Based Employee Management.

---

# Authentication

Login using

Username

Password

JWT

Refresh Token

Forgot Password

Mobile OTP

Email Verification

Logout

Password Change

Password Reset

---

# Device Authentication

This software is designed for small businesses.

A shop has only one account.

That account can be used simultaneously on multiple devices.

Employees will use the same credentials.

However security must be implemented.

Whenever login happens from a new device:

Detect unknown device

Generate OTP

Send OTP to registered mobile number

Verify OTP

Mark device as Trusted

Save trusted device information

Future logins from trusted devices must NOT require OTP.

Trusted device fields

Device ID

Device Name

Operating System

Browser

Last Login Time

Created Time

Status

Shop Owner can remove any trusted device.

Once removed,

that device requires OTP again.

---

# Multi Device Login

Allow unlimited simultaneous logins.

Android

Desktop

Laptop

Tablet

Web Browser

All devices should work simultaneously.

---

# Shop

One Shop

One Account

One Subscription

Each shop contains

Shop Name

Owner Name

Business Name

GST Number

PAN (Optional)

Email

Mobile

Address

Logo

Invoice Settings

Currency

Timezone

Subscription

Status

---

# Subscription

Every Shop has exactly one active subscription.

Subscription Plans

Starter

₹49 per month

Business

₹99 per month

Only the Shop subscription controls access.

Employees are never billed separately.

If subscription expires

Disable Billing

Disable Purchase

Disable Inventory Updates

Allow Read Only Reports

Allow Subscription Renewal

---

# Razorpay Integration

Razorpay is ONLY used for subscription payments.

Never use Razorpay for customer billing.

Implement

Create Order

Verify Payment

Payment Success

Payment Failed

Webhook Verification

Subscription Renewal

Payment History

Invoice History

Store Razorpay Order ID

Store Razorpay Payment ID

Store Signature

Verify Signature

Use Environment Variables

---

# Notification

Use notifications only for required features.

SMS

Only

Login OTP

Forgot Password OTP

Mobile Verification OTP

Email

Only

Email Verification

Password Reset

Welcome Email

WhatsApp

Only

Invoice

Estimate

Quotation

Outstanding Reminder

Payment Reminder

No promotional messages.

---

# Billing Module

GST Invoice

Non GST Invoice

Estimate

Quotation

Invoice

Barcode Billing

Invoice Number Generator

Discount

Tax Calculation

Round Off

Cash Payment

UPI Payment

Card Payment

Delete Invoice

Soft Delete

Restore Deleted Invoice

Archive Deleted Invoice

Print Invoice

PDF Invoice

WhatsApp Invoice

Search Invoice

Invoice History

---

# Inventory

Products

Categories

Brands

Barcode

SKU

Purchase Price

Selling Price

Stock

Low Stock

Stock History

Stock Adjustment

Product Search

Product Filter

---

# Customer

Customer CRUD

Outstanding Balance

Ledger

Purchase History

Customer Search

Mobile Search

Outstanding Reminder

---

# Purchase

Purchase Entry

Supplier

Purchase Return

Purchase History

Stock Update

Purchase Analytics

---

# Expense

Expense Entry

Expense Category

Expense Report

Daily Expense

Monthly Expense

Yearly Expense

---

# Dashboard

Today's Sales

Today's Purchase

Today's Expenses

Profit

Loss

Outstanding

Top Selling Products

Low Stock Products

Recent Bills

Business Growth

Monthly Growth

---

# Smart Reports

Daily Sales

Monthly Sales

Yearly Sales

Profit Report

Expense Report

Purchase Report

Inventory Report

GST Report

Deleted Bills Report

Top Customers

Top Products

Low Stock Report

Business Growth Report

---

# Admin Panel

View All Shops

Active Shops

Expired Shops

Blocked Shops

Subscriptions

Revenue

Payments

Support

System Dashboard

---

# Database

Design a normalized PostgreSQL database.

Every business table must contain

id

shop_id

created_at

updated_at

created_by

updated_by

deleted

Indexes

Foreign Keys

Unique Constraints

Optimized Queries

Pagination

Soft Delete

---

# Security

JWT

Refresh Token

Password Encryption

Device Authentication

OTP Verification

Rate Limiting

SQL Injection Protection

XSS Protection

Validation

Secure Headers

Global Exception Handling

Audit Logs

---

# API Standards

REST APIs

Pagination

Sorting

Searching

Filtering

Validation

Standard Response Structure

Standard Error Response

Swagger Documentation

---

# Logging

Request Logging

Response Logging

Error Logging

Payment Logging

Authentication Logging

Device Login Logging

Audit Logging

---

# Testing

JUnit

Mockito

Integration Tests

Controller Tests

Service Tests

Repository Tests

---

# Docker

Dockerfile

Docker Compose

PostgreSQL Container

Redis Container

Application Container

---

# Project Generation Rules

Generate the project module by module.

For every module generate:

1. Database Design

2. ER Diagram (text format)

3. Entity Classes

4. DTO Classes

5. Repository

6. Service

7. Service Implementation

8. Mapper

9. Validation

10. Exception Classes

11. Controller

12. Swagger Documentation

13. Unit Tests

14. Integration Tests

15. API Request Examples

16. API Response Examples

17. Folder Structure

18. Best Practices

19. Security Considerations

20. Complete Working Code

Never skip any class.

Never generate TODO comments.

Never generate placeholder methods.

Write production-ready code.

Follow SOLID principles.

Follow Clean Code principles.

Write reusable code.

Optimize for scalability and maintainability.

After completing one module, wait for approval before generating the next module.
