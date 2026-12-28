package com.example.basic;

public class RecordState {
    // true saat perekaman sedang berjalan, dipakai tombol melayang dan aplikasi
    public static volatile boolean isRecording = false;

    // Waktu mulai rekam (dalam milidetik), dipakai untuk menghitung timer
    public static volatile long startTimeMs = 0;
}
