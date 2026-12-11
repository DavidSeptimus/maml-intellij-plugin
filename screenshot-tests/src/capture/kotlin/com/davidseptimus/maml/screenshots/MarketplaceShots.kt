package com.davidseptimus.maml.screenshots

import org.junit.Assert.assertEquals
import org.junit.FixMethodOrder
import org.junit.Test
import com.intellij.remoterobot.utils.waitFor
import org.junit.runners.MethodSorters
import java.awt.event.KeyEvent
import java.time.Duration

/**
 * One test per raw capture in docs/marketplace/screenshots/. docs/marketplace/shots.yaml composes them into slides.
 * Run a single capture with -Pshots=<test name>, for example -Pshots=overview.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class MarketplaceShots : MarketplaceShotBase() {

    /**
     * Opens gateway.maml as every capture of it expects, whatever an earlier test or run left: the sample text, the
     * folding outline always shown, `listen` folded, and the intention bulb as [showIntentionBulb] says.
     */
    private fun openGateway(showIntentionBulb: Boolean = true) {
        showFoldingOutline(showIntentionBulb)
        resetFile("gateway.maml")
        openFile("gateway.maml")
        collapseFoldAt("listen: {")
    }

    /** Slide 1: highlighting with coloured escapes, folding and the structure view. */
    @Test
    fun overview() {
        openGateway(showIntentionBulb = false)
        showOnlyToolWindow("Structure", width = 330)
        hideStructureRoot()
        // At the end of the line, not inside a word.
        moveCaretTo("\$bytes\"", offsetInMatch = "\$bytes\"".length)
        scrollToTop()
        focusEditor()
        Thread.sleep(1500)
        capture("overview")
    }

    /** Slide 2: an invalid value, underlined, with its message and fix. */
    @Test
    fun invalidValue() {
        // The bulb would sit on the line above the error, since the error line's indent leaves it no room.
        showFoldingOutline(showIntentionBulb = false)
        resetFile("alerts.maml")
        openFile("alerts.maml")
        showOnlyToolWindow(null)
        moveCaretTo("🚨")
        waitForHighlight("ERROR")
        expectPopup("the error description") { runEditorAction("ShowErrorDescription") }
        capture("invalid-value")
    }

    /**
     * Hides the structure view's root row, the file, whose location is the sample project's folder. The keys are
     * still all there, one level up.
     */
    private fun hideStructureRoot() {
        val hidden = callJs<Boolean>(
            """
            var tw = com.intellij.openapi.wm.ToolWindowManager.getInstance($PROJECT).getToolWindow("Structure");
            function find(c) {
                if (c instanceof javax.swing.JTree && c.isShowing()) return c;
                if (c instanceof java.awt.Container) {
                    var kids = c.getComponents();
                    for (var k = 0; k < kids.length; k++) { var f = find(kids[k]); if (f != null) return f; }
                }
                return null;
            }
            var tree = find(tw.getComponent());
            if (tree != null) { tree.setRootVisible(false); tree.setShowsRootHandles(true); }
            tree != null;
            """,
            runInEdt = true,
        )
        check(hidden) { "the structure view has no tree showing" }
        Thread.sleep(500)
    }

    /** Slide 3: schema completion, and a schema warning with the schema's documentation. */
    @Test
    fun schema() {
        showFoldingOutline()
        resetFile("service.maml")
        openFile("service.maml")
        showOnlyToolWindow(null)
        waitForHighlight("WARNING")

        expectPopup("the schema warning tooltip") { hover("\"three\"") }
        Thread.sleep(1000)
        capture("schema-warning")

        parkMouse()
        dismissPopups()
        // The sample has no trailing spaces, which an editor or a save could strip: indent the empty line here.
        insertAfter("health-check: {\n", "    ")
        moveCaretTo("health-check: {\n    ", offsetInMatch = "health-check: {\n    ".length)
        focusEditor()
        expectPopup("the completion list") { runEditorAction("CodeCompletion") }
        Thread.sleep(1000)
        capture("schema-completion")
        dismissPopups()
        resetFile("service.maml")
    }

    /** Slide 4: in-place rename of a key in an array of objects. */
    @Test
    fun rename() {
        openGateway()
        showOnlyToolWindow(null)
        moveCaretTo("timeout", offsetInMatch = 2)
        scrollToLine(20)
        focusIdeWindow()
        focusEditor()
        runEditorAction("RenameElement")
        waitFor(Duration.ofSeconds(10), Duration.ofMillis(300), "the in-place rename to start") {
            callJs(
                "com.intellij.codeInsight.template.impl.TemplateManagerImpl.getTemplateState($EDITOR) != null",
                runInEdt = true,
            )
        }
        // The rename selects the whole name; go to its end and add to it.
        pressKey(KeyEvent.VK_RIGHT)
        type("-seconds")
        // Both array items are renamed as you type; the key under upstream-defaults is not.
        waitFor(Duration.ofSeconds(10), Duration.ofMillis(300), "both array items to be renamed") {
            callJs<Int>("$EDITOR.getDocument().getText().split(\"timeout-seconds:\").length - 1", runInEdt = true) == 2
        }
        Thread.sleep(500)
        capture("rename")
        dismissPopups()
        resetFile("gateway.maml")
    }

    /** Slide 5: Copy Reference and Copy mx Query on the same key, and what each copies. */
    @Test
    fun copyPaths() {
        openGateway()
        showOnlyToolWindow(null)
        moveCaretTo("rate-limit", offsetInMatch = 2, occurrence = 1)
        scrollToLine(20)
        focusEditor()

        val reference = copiedBy("CopyReference")
        val mxQuery = copiedBy("MamlCopyMxQuery")
        println("Copy Reference: $reference")
        println("Copy mx Query:  $mxQuery")
        // docs/marketplace/shots.yaml quotes both; change it with them.
        assertEquals("routes[1].rate-limit", reference)
        assertEquals(".routes[1][\"rate-limit\"]", mxQuery)

        focusIdeWindow()
        expectPopup("the editor context menu") { rightClickAfter("rate-limit:", occurrence = 1) }
        expectPopup("the Copy / Paste Special submenu") { hoverMenuItem("Copy / Paste Special") }
        capture("copy-menu")
        dismissPopups()
    }

    /** Slide 6: the MAML code style page and its preview. */
    @Test
    fun codeStyle() {
        openGateway()
        showOnlyToolWindow(null)
        // Indent detection is on by default, and the page then opens with a notice about it that has nothing to do
        // with MAML.
        runJs(
            """
            com.intellij.application.options.CodeStyle.getDefaultSettings().AUTODETECT_INDENTS = false;
            com.intellij.application.options.CodeStyle.getSettings($PROJECT).AUTODETECT_INDENTS = false;
            com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater(new java.lang.Runnable({
                run: function() {
                    com.intellij.ide.actions.ShowSettingsUtilImpl.showSettingsDialog($PROJECT, "preferences.sourceCode.MAML", null);
                }
            }));
            """,
        )
        waitFor(Duration.ofSeconds(30), Duration.ofMillis(500), "the Settings dialog") { fitSettingsWindow() }
        Thread.sleep(1000)
        clickText("Wrapping and Braces")
        // The preview gets the width the options table leaves. Narrow the settings tree so the page is wider; Settings
        // remembers the proportion, so it is set every time.
        val split = callJs<String>(
            """
            var count = 0;
            function walk(c) {
                if (c instanceof com.intellij.openapi.ui.Splitter && c.getParent() != null
                        && c.getParent().getClass().getSimpleName() == "SettingsEditor") {
                    c.setProportion(0.15);
                    count++;
                }
                if (c instanceof java.awt.Container) {
                    var kids = c.getComponents();
                    for (var k = 0; k < kids.length; k++) walk(kids[k]);
                }
            }
            var windows = java.awt.Window.getWindows();
            for (var w = 0; w < windows.length; w++) if (windows[w].isShowing() && windows[w] instanceof javax.swing.JDialog) walk(windows[w]);
            "" + count;
            """,
            runInEdt = true,
        )
        check(split == "1") { "expected one settings splitter, found $split" }
        Thread.sleep(1500)
        capture("code-style")
        closeDialogs()
    }

    /** Fits the Settings dialog inside the capture; false while it is not showing yet. */
    private fun fitSettingsWindow(): Boolean {
        val r = captureRect()
        return callJs(
            """
            var fitted = false;
            var windows = java.awt.Window.getWindows();
            for (var i = 0; i < windows.length; i++) {
                var w = windows[i];
                if (w.isShowing() && (w instanceof javax.swing.JDialog)) {
                    w.setBounds(${r.x + 40}, ${r.y + 30}, ${r.width - 80}, ${r.height - 50});
                    w.validate();
                    fitted = true;
                }
            }
            fitted;
            """,
            runInEdt = true,
        )
    }
}
