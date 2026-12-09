# The shell talks to the page through WebViewCompat.addWebMessageListener (no @JavascriptInterface,
# no reflection), so R8 needs no extra keep rules. Keep line numbers for readable crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
