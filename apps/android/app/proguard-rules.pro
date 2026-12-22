# The app is small: keep its own classes whole, so nothing read by name is lost, and let R8 shrink the libraries.
-keep class app.shashwata.** { *; }
