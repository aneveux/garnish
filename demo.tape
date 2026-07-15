Output docs/demo.gif
Set Shell "bash"
Set FontSize 15
Set Width 1100
Set Height 380
Set TypingSpeed 80ms
Set Theme "Catppuccin Mocha"
Set Padding 12

# Build if needed, then launch the demo
Type "cd garnish-demo && ./run.sh --native"
Enter
Sleep 3s

# --- Beat 1: picker is open, all 15 items visible, preview pane shown ---
Sleep 800ms

# --- Beat 2: fuzzy-filter down to git commands ---
Type "git"
Sleep 1s

# --- Beat 3: navigate - preview updates on each move ---
Down
Sleep 400ms
Down
Sleep 400ms
Down
Sleep 600ms

# --- Beat 4: multi-select two items with Tab ---
Tab
Sleep 400ms
Up
Sleep 300ms
Tab
Sleep 700ms

# --- Beat 5: confirm first batch - output prints above picker ---
Enter
Sleep 1200ms

# --- Beat 6: grammar query — prefix anchor + negation ---
Backspace 3
Type "^git !stash"
Sleep 1s

# --- Beat 7: mark one more, confirm ---
Tab
Sleep 400ms
Enter
Sleep 1000ms

# --- Beat 8: clear and show exact-match grammar ---
Backspace 11
Type "'commit"
Sleep 900ms

# --- Beat 9: quit ---
Escape
Sleep 500ms
