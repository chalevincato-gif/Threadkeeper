@echo off
title Threadkeeper DB Setup
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0setup-database.ps1"
