# Build-time keep rules for the MultiThemer library.
#
# These rules apply only while this module is minified to produce the AAR.
# They keep the library's public API from being removed so that consumers can still reference it.

-keep public class com.ministren.multithemer.MultiThemer {
    public *;
}

-keep public class com.ministren.multithemer.ColorTheme {
    public *;
}

-keep public class com.ministren.multithemer.MultiThemeActivity {
    public *;
}

-keep public class com.ministren.multithemer.MultiThemerListFragment {
    public *;
}

-keep public enum com.ministren.multithemer.MultiThemer$THEME {
    public *;
}

-keep public class com.ministren.multithemer.MultiThemer$Builder {
    public *;
}
