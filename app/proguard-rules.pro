# PDFBox yansima ile yukleniyor (fontlar, kripto saglayicilari, renk uzayi).
-keep class org.apache.pdfbox.** { *; }
-dontwarn org.apache.pdfbox.**

# PDFBox'un kullandigi javax.xml / bouncycastle siniflari Android'de yok;
# eksik olduklarinda derleme uyarisi vermesin.
-dontwarn javax.xml.**
-dontwarn org.bouncycastle.**
-dontwarn org.apache.commons.logging.**

# PDFBox loglama icin java.util.logging kullaniyor.
-dontwarn java.util.logging.**

# JPEG2000 cozucusu istege bagli ayri bir paket (jp2-android). Uygulama PDFBox'u
# yalnizca METIN cikarmak icin kullaniyor; sayfa goruntusu sistemin PdfRenderer'i
# ile uretiliyor, yani JPXFilter hicbir zaman cagrilmiyor.
-dontwarn com.gemalto.jp2.**
