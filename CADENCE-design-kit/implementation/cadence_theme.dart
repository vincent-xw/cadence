import 'package:flutter/material.dart';

abstract final class CadenceTheme {
  static const background = Color(0xFF07131B);
  static const backgroundDeep = Color(0xFF071019);
  static const surface = Color(0xFF10232D);
  static const surfaceRaised = Color(0xFF1B333F);
  static const surfaceTeal = Color(0xFF143A3C);
  static const border = Color(0xFF304C5A);
  static const borderStrong = Color(0xFF526E7D);
  static const textPrimary = Color(0xFFF8FBFC);
  static const textSecondary = Color(0xFFB3C0C8);
  static const textMuted = Color(0xFF8398A4);
  static const textOnAccent = Color(0xFF07191D);
  static const accentCyan = Color(0xFF25F4D7);
  static const accentMint = Color(0xFF5EFCD1);
  static const accentLime = Color(0xFFB2FB8F);
  static const ringLight = Color(0xFF7AF4F3);
  static const quadrant = Color(0xFFDCF882);
  static const track = Color(0xFF364E5D);
  static const dangerStart = Color(0xFFFEA344);
  static const dangerMid = Color(0xFFFF835E);
  static const dangerEnd = Color(0xFFFD5860);
  static const success = Color(0xFF66F787);
  static const primaryGradient = LinearGradient(
    begin: Alignment.centerLeft, end: Alignment.centerRight,
    colors: [Color(0xFF25F4D7), Color(0xFF5EFCD1), Color(0xFFB2FB8F)],
    stops: [0.0, 0.48, 1.0],
  );
  static const stopGradient = LinearGradient(
    begin: Alignment.centerLeft, end: Alignment.centerRight,
    colors: [Color(0xFFFEA344), Color(0xFFFF835E), Color(0xFFFD5860)],
    stops: [0.0, 0.48, 1.0],
  );
  static const cardGradient = LinearGradient(
    begin: Alignment.topLeft, end: Alignment.bottomRight,
    colors: [Color(0xFF1B333F), Color(0xFF10232D), Color(0xFF143A3C)],
    stops: [0.0, 0.62, 1.0],
  );
  static const sheetGradient = LinearGradient(
    begin: Alignment.topCenter, end: Alignment.bottomCenter,
    colors: [Color(0xFF16323D), Color(0xFF091923)],
    stops: [0.0, 1.0],
  );
  static const ringGradient = LinearGradient(
    begin: Alignment.topCenter, end: Alignment.bottomCenter,
    colors: [Color(0xFF7AF4F3), Color(0xFF25F4D7), Color(0xFF287C81)],
    stops: [0.0, 0.5, 1.0],
  );
  static const sliderGradient = LinearGradient(
    begin: Alignment.centerLeft, end: Alignment.centerRight,
    colors: [Color(0xFF25F4D7), Color(0xFFB2FB8F)],
    stops: [0.0, 1.0],
  );
  static const primaryGlow = BoxShadow(color: Color(0x4725F4D7), blurRadius: 24);
  static const stopGlow = BoxShadow(color: Color(0x40FD5860), blurRadius: 24);
  static const cardRadius = 20.0;
  static const buttonRadius = 24.0;
  static Duration beatInterval(int bpm) => Duration(microseconds: (60000000 / bpm).round());
}
