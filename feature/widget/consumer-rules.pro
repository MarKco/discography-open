# Glance instantiates ActionCallbacks reflectively by class name (actionRunCallback<T>()):
# its own rule keeps the class, not the no-arg constructor.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
