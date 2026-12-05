@echo off
title TAPRO - Tape Production System
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
    echo Java belum terpasang di komputer ini.
    echo Pasang Java 17 atau lebih baru, lalu jalankan berkas ini lagi.
    echo Rincian ada di BACA_SAYA.txt
    pause
    exit /b 1
)

if not exist config.properties (
    if exist config.properties.example (
        copy config.properties.example config.properties >nul
        echo Berkas config.properties dibuat dari contoh.
        echo Buka config.properties dengan Notepad bila user atau sandi MySQL Anda berbeda.
        echo.
    )
)

if not exist tapro-1.0.0.jar (
    echo Berkas tapro-1.0.0.jar tidak ditemukan di folder ini.
    pause
    exit /b 1
)

java -jar tapro-1.0.0.jar
if errorlevel 1 (
    echo.
    echo Aplikasi berhenti dengan galat. Periksa:
    echo  1. MySQL/XAMPP sudah dalam status Running
    echo  2. Basis data db_tapro sudah diimpor dari tapro_tahap2.sql
    echo  3. Isi config.properties sudah sesuai
    pause
)
