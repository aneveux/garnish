/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.demo;

import java.util.List;

import dev.tamboui.toolkit.app.InlineApp;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.tui.InlineTuiConfig;
import dev.tamboui.tui.bindings.BindingSets;
import dev.tamboui.tui.bindings.Bindings;

import me.neveux.garnish.picker.FuzzyPicker;
import me.neveux.garnish.picker.Garnish;
import me.neveux.garnish.picker.PickerConfig;
import me.neveux.garnish.picker.PickerIcons;
import me.neveux.garnish.picker.PreviewPosition;
import me.neveux.garnish.theme.PickerTheme;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.markupText;
import static dev.tamboui.toolkit.Toolkit.text;

/**
 * Inline demo for garnish's {@link FuzzyPicker}.
 *
 * Type to fuzzy-filter the list, navigate with ↑↓, confirm with Enter to print
 * the choice above the viewport, and Esc to quit. Runs inline — no alternate screen.
 */
public class InlineDemo extends InlineApp {

    private static final List<String> COMMANDS = List.of(
            "git checkout", "git commit --amend", "git config --global",
            "git rebase --interactive", "git stash pop", "git log --oneline",
            "docker compose up -d", "docker image prune -a", "kubectl get pods",
            "kubectl logs -f", "mvn clean install", "mvn -Pnative package",
            "npm run build", "cargo build --release", "go test ./...");

    private int roundCount = 0;

    private final FuzzyPicker<String> picker = Garnish.fuzzyPicker(
            COMMANDS,
            PickerConfig.<String>defaults()
                    .prompt("❯ ")
                    .placeholder("Fuzzy-find commands…  (↑↓ move, Tab mark, Enter run, Esc quit)")
                    .height(12)
                    .multiSelect(true)
                    .grammar(true)
                    .showCounter(true)
                    .header("Pick commands  ('exact ^prefix suffix$ !negate  |  space = AND)")
                    .theme(PickerTheme.dracula())
                    .icons(PickerIcons.defaults())
                    .inputBorder(true)
                    .listBorder(true)
                    .preview(cmd -> "# " + cmd + "\n\n**Usage:**\n  `" + cmd + "`\n\n*Press Enter to run, Tab to mark.*")
                    .previewMarkdown(true)
                    .previewWidth(45)
                    .previewPosition(PreviewPosition.RIGHT)
                    .onSelectMany(this::onChoose)
                    .onCancel(this::quit));

    private void onChoose(List<String> commands) {
        roundCount++;
        println(markupText(
                "[dim]" + roundCount + ".[/dim]  ran [cyan]" + String.join(", ", commands) + "[/cyan]"));
    }

    @Override
    protected InlineTuiConfig configure(int height) {
        Bindings noFocusNext = BindingSets.defaults().toBuilder().unbind("focusNext").build();
        return InlineTuiConfig.builder(height)
                .bindings(noFocusNext)
                .build();
    }

    @Override
    protected int height() {
        return 13;
    }

    @Override
    protected Element render() {
        return column(
                text("━━ garnish FuzzyPicker demo ━━").bold().cyan(),
                picker);
    }

    public static void main(String[] args) throws Exception {
        new InlineDemo().run();
    }
}
