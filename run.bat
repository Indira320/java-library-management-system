@echo off
javac Main.java
if errorlevel 1 pause && exit /b
java Main
