package com.davidseptimus.maml.screenshots

import com.intellij.remoterobot.RemoteRobot
import com.intellij.remoterobot.fixtures.CommonContainerFixture
import com.intellij.remoterobot.search.locators.byXpath
import com.intellij.remoterobot.utils.keyboard
import com.intellij.remoterobot.utils.waitFor
import org.junit.After
import org.junit.Before
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.InputEvent
import java.io.File
import java.time.Duration
import java.util.Base64
import javax.imageio.ImageIO

/**
 * Remote Robot plumbing for the Marketplace captures, adapted from Mermaid Studio's `DocScreenshotBase`.
 *
 * Every capture is a 3840×2160 PNG: the IDE window is [FRAME_WIDTH]×[FRAME_HEIGHT] points on a Retina (2×) display, and
 * `screencapture -R` grabs the 1920×1080-point rectangle [INSET] points inside it. The IDE is zoomed to [IDE_ZOOM], so it
 * lays out as a 1280×720 window would, and mpshots gets `uiScale: 3` (2 × 1.5). The extra pixels let a slide use a
 * tighter crop without upscaling. The inset keeps the window's rounded corners, and the desktop behind them, out of the
 * picture. Popups are separate windows on macOS, and a rectangle capture includes them where a window capture would
 * not.
 *
 * macOS only: it uses `screencapture` and `osascript`.
 */
abstract class MarketplaceShotBase {

    protected lateinit var robot: RemoteRobot
    protected lateinit var ideFrame: CommonContainerFixture

    private val port = System.getProperty("robot.server.port", "8082")
    protected val outputDir = File(System.getProperty("shots.output.dir") ?: error("shots.output.dir is not set")).also { it.mkdirs() }
    private val projectDir = File(System.getProperty("shots.project.dir") ?: error("shots.project.dir is not set"))

    @Before
    fun setUp() {
        robot = RemoteRobot("http://127.0.0.1:$port")
        waitFor(Duration.ofMinutes(3), Duration.ofSeconds(2), "the robot server on port $port") {
            runCatching { callJs<Boolean>("true") }.getOrDefault(false)
        }
        SampleProject.create(projectDir)
        openSampleProject()
        ideFrame = sampleProjectFrame()
        waitForSmartMode()
        useDarkTheme()
        zoomIde()
        placeFrame()
        focusIdeWindow()
        dismissNotifications()
        parkMouse()
    }

    @After
    fun tearDown() {
        runCatching { dismissPopups() }
        // A test that failed with Settings open would leave a dialog that blocks the next test's document writes.
        runCatching { closeDialogs() }
        runCatching { closeAllEditors() }
    }

    /** Closes every showing dialog, such as Settings, as its close button would. */
    protected fun closeDialogs() {
        runJs(
            """
            var windows = java.awt.Window.getWindows();
            for (var i = 0; i < windows.length; i++) {
                var w = windows[i];
                if (w.isShowing() && (w instanceof javax.swing.JDialog)) {
                    w.dispatchEvent(new java.awt.event.WindowEvent(w, java.awt.event.WindowEvent.WINDOW_CLOSING));
                }
            }
            """,
            runInEdt = true,
        )
        Thread.sleep(500)
    }

    // =========================================================================
    // Scripts in the IDE
    // =========================================================================

    /**
     * Runs [script] in the IDE. With [runInEdt], it runs through `Application.invokeAndWait`, which holds the
     * write-intent lock that document, caret and folding changes need. Remote Robot's own EDT option does not take
     * that lock, and 2026.x refuses such changes without it.
     *
     * A script that changes a document passes [writes]: it then runs in the non-modal state, which the platform
     * requires for writes. Other scripts run in any modality, so they also run while a popup or dialog is open.
     */
    protected fun runJs(script: String, runInEdt: Boolean = false, writes: Boolean = false) {
        robot.runJs(if (runInEdt) onEdt(script, writes) else script, runInEdt = false)
    }

    protected fun <T> callJs(script: String, runInEdt: Boolean = false, writes: Boolean = false): T =
        robot.callJs(if (runInEdt) onEdt(script, writes) + "\nresult;" else script, runInEdt = false)

    private fun onEdt(script: String, writes: Boolean) = """
        var result = null;
        com.intellij.openapi.application.ApplicationManager.getApplication().invokeAndWait(new java.lang.Runnable({
            run: function() { result = eval(${js(script)}); }
        }), com.intellij.openapi.application.ModalityState.${if (writes) "nonModal" else "any"}());
    """

    // =========================================================================
    // Sample project and IDE state
    // =========================================================================

    private fun openSampleProject() {
        val path = js(projectDir.absolutePath)
        runJs(
            """
            var path = java.nio.file.Paths.get($path);
            var open = com.intellij.openapi.project.ProjectManager.getInstance().getOpenProjects();
            var found = false;
            for (var i = 0; i < open.length; i++) {
                if (open[i].getBasePath() != null && java.nio.file.Paths.get(open[i].getBasePath()).equals(path)) found = true;
            }
            if (!found) {
                com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater(new java.lang.Runnable({
                    run: function() { com.intellij.ide.impl.ProjectUtil.openOrImport(path.toString(), null, true); }
                }));
            }
            """,
            runInEdt = false,
        )
        waitFor(Duration.ofMinutes(2), Duration.ofSeconds(1), "the sample project to open") {
            callJs<Boolean>(
                """
                var ps = com.intellij.openapi.project.ProjectManager.getInstance().getOpenProjects();
                var ok = false;
                for (var i = 0; i < ps.length; i++) if (ps[i].getBasePath() != null && java.nio.file.Paths.get(ps[i].getBasePath()).equals(java.nio.file.Paths.get($path))) ok = ps[i].isInitialized();
                ok;
                """,
            )
        }
    }

    /** The frame of the sample project; the welcome screen's frame is an IdeFrameImpl too. */
    private fun sampleProjectFrame(): CommonContainerFixture {
        var frame: CommonContainerFixture? = null
        waitFor(Duration.ofMinutes(2), Duration.ofSeconds(1), "the sample project's frame") {
            frame = robot.findAll<CommonContainerFixture>(byXpath("//div[@class='IdeFrameImpl']")).firstOrNull {
                it.callJs("component.getProject() != null && component.getProject().getName() == \"$PROJECT_NAME\"", runInEdt = true)
            }
            frame != null
        }
        return frame!!
    }

    private fun waitForSmartMode() {
        waitFor(Duration.ofMinutes(3), Duration.ofSeconds(1), "indexing to finish") {
            callJs<Boolean>("!com.intellij.openapi.project.DumbService.isDumb($PROJECT)")
        }
    }

    /** Islands Dark, the default dark theme, with its editor scheme. Falls back to Dark on IDEs without Islands. */
    private fun useDarkTheme() {
        val theme = callJs<String>(
            """
            var lm = com.intellij.ide.ui.LafManager.getInstance();
            var it = lm.getInstalledThemes().iterator();
            var islands = null, dark = null;
            while (it.hasNext()) {
                var t = it.next();
                if (t.getName() == "Islands Dark") islands = t;
                if (t.getName() == "Dark") dark = t;
            }
            var target = islands != null ? islands : dark;
            if (target == null) throw "neither Islands Dark nor Dark is installed";
            var current = lm.getCurrentUIThemeLookAndFeel();
            if (current == null || current.getName() != target.getName()) {
                lm.setAutodetect(false);
                lm.setCurrentLookAndFeel(target, false);
                lm.updateUI();
            }
            lm.getCurrentUIThemeLookAndFeel().getName() + " / " +
                com.intellij.openapi.editor.colors.EditorColorsManager.getInstance().getGlobalScheme().getName();
            """,
            runInEdt = true,
        )
        println("Theme: $theme")
    }

    /** View > Appearance > Zoom IDE, which scales the editor font too. */
    private fun zoomIde() {
        val scale = callJs<Any>(
            """
            var utils = com.intellij.ide.ui.UISettingsUtils.getInstance();
            if (Math.abs(utils.getCurrentIdeScale() - $IDE_ZOOM) > 0.001) {
                utils.setCurrentIdeScale($IDE_ZOOM);
                com.intellij.ide.ui.LafManager.getInstance().updateUI();
                com.intellij.ide.ui.UISettings.getInstance().fireUISettingsChanged();
                com.intellij.openapi.editor.EditorFactory.getInstance().refreshAllEditors();
            }
            "" + utils.getCurrentIdeScale();
            """,
            runInEdt = true,
        )
        println("IDE zoom: $scale")
        Thread.sleep(1500)
    }

    /**
     * Puts the IDE window at a fixed size, [FRAME_MARGIN] points inside the part of the main screen that the menu bar
     * and the Dock leave free, so every capture has the same frame and nothing of the desktop overlaps it.
     */
    private fun placeFrame() {
        val problem = ideFrame.callJs<String>(
            """
            var free = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            var x = free.x + $FRAME_MARGIN, y = free.y + $FRAME_MARGIN;
            if (x + $FRAME_WIDTH > free.x + free.width || y + $FRAME_HEIGHT > free.y + free.height) {
                "the screen has " + free.width + "×" + free.height + " points free of the menu bar and Dock; " +
                    "the capture needs ${FRAME_WIDTH + FRAME_MARGIN}×${FRAME_HEIGHT + FRAME_MARGIN}";
            } else {
                var f = javax.swing.SwingUtilities.getWindowAncestor(component);
                if (f == null) f = component;
                if (f.getExtendedState() != java.awt.Frame.NORMAL) f.setExtendedState(java.awt.Frame.NORMAL);
                f.setBounds(x, y, $FRAME_WIDTH, $FRAME_HEIGHT);
                f.validate();
                "";
            }
            """,
            runInEdt = true,
        )
        check(problem.isEmpty()) { problem }
        Thread.sleep(800)
    }

    // =========================================================================
    // Capture
    // =========================================================================

    /** The screen rectangle that [capture] saves, in points. */
    protected fun captureRect(): Rectangle {
        val b = ideFrame.callJs<String>(
            """
            var f = javax.swing.SwingUtilities.getWindowAncestor(component);
            if (f == null) f = component;
            var l = f.getLocationOnScreen();
            l.x + "," + l.y + "," + f.getWidth() + "," + f.getHeight();
            """,
            runInEdt = true,
        ).split(",").map { it.trim().toInt() }
        check(b[2] == FRAME_WIDTH && b[3] == FRAME_HEIGHT) { "IDE window is ${b[2]}×${b[3]}, expected $FRAME_WIDTH×$FRAME_HEIGHT" }
        return Rectangle(b[0] + INSET, b[1] + INSET, FRAME_WIDTH - 2 * INSET, FRAME_HEIGHT - 2 * INSET)
    }

    /** Saves the IDE window and whatever popups are over it as `<name>.png`, and checks it is 3840×2160. */
    protected fun capture(name: String) {
        expireNotifications()
        val r = captureRect()
        val file = File(outputDir, "$name.png")
        file.delete() // so a capture that writes nothing cannot pass with an earlier run's file
        val process = ProcessBuilder("screencapture", "-x", "-R", "${r.x},${r.y},${r.width},${r.height}", file.absolutePath)
            .redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0 && file.exists()) { "screencapture failed: $output" }
        val image = ImageIO.read(file) ?: error("${file.name} is not a readable PNG: $output")
        check(image.width == 3840 && image.height == 2160) {
            "${file.name} is ${image.width}×${image.height}; the capture needs a Retina (2×) main display"
        }
        println("Saved ${file.absolutePath}")
    }

    /**
     * Moves the pointer where it shows nothing. [setUp] parks it, and a test parks it again after hovering, before it
     * opens a popup: moving the pointer while a tooltip is open can close it, so [capture] never moves it.
     */
    protected fun parkMouse() {
        val r = captureRect()
        // Inside the window, over the empty bottom-right of the editor (or of the Settings preview), where nothing reacts
        // to hover. screencapture leaves the pointer out. Outside the window it could reach a screen edge and bring up
        // the Dock or a hot corner.
        Robot().mouseMove(r.x + r.width - 200, r.y + r.height - 160)
        Thread.sleep(200)
    }

    // =========================================================================
    // Window, focus and popups
    // =========================================================================

    protected fun focusIdeWindow() {
        val pid = callJs<Int>(
            "java.lang.Integer.parseInt(java.lang.management.ManagementFactory.getRuntimeMXBean().getName().split(\"@\")[0])",
        )
        val process = ProcessBuilder(
            "osascript", "-e",
            "tell application \"System Events\" to set frontmost of (first process whose unix id is $pid) to true",
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        // Without focus, keystrokes and clicks go to whatever app is in front.
        check(process.waitFor() == 0) {
            "could not bring the IDE to the front (does the terminal have Automation permission for System Events?): $output"
        }
        Thread.sleep(500)
    }

    protected fun dismissPopups() {
        ideFrame.keyboard { escape(); escape() }
        Thread.sleep(300)
    }

    /**
     * Expires notifications raised since [setUp], which hides their balloons, right before a capture. Unlike
     * [dismissNotifications] it leaves other popups alone, so the tooltip or menu being captured stays open.
     */
    private fun expireNotifications() {
        val errors = callJs<String>(
            """
            var errors = [];
            try {
                var manager = com.intellij.notification.NotificationsManager.getNotificationsManager();
                var Notification = java.lang.Class.forName(
                    "com.intellij.notification.Notification", false, manager.getClass().getClassLoader());
                var ps = com.intellij.openapi.project.ProjectManager.getInstance().getOpenProjects();
                for (var p = 0; p < ps.length; p++) {
                    var arr = manager.getNotificationsOfType(Notification, ps[p]);
                    for (var i = 0; i < arr.length; i++) arr[i].expire();
                }
                var appArr = manager.getNotificationsOfType(Notification, null);
                for (var i = 0; i < appArr.length; i++) appArr[i].expire();
            } catch (e) { errors.push("" + e); }
            // An internal error logged during the test would leave the red IDE-error indicator in the status bar.
            try { com.intellij.diagnostic.MessagePool.getInstance().clearErrors(); } catch (e) { errors.push("message pool: " + e); }
            errors.join("; ");
            """,
            runInEdt = true,
        )
        check(errors.isEmpty()) { "could not expire notifications: $errors" }
    }

    /** Expires notifications and removes balloons, so nothing from startup sits in a corner of a capture. */
    protected fun dismissNotifications() {
        val errors = callJs<String>(
            """
            var errors = [];
            try {
                var manager = com.intellij.notification.NotificationsManager.getNotificationsManager();
                // Rhino has no `.class` on Java classes; load the Class object by name.
                var Notification = java.lang.Class.forName(
                    "com.intellij.notification.Notification", false, manager.getClass().getClassLoader());
                var ps = com.intellij.openapi.project.ProjectManager.getInstance().getOpenProjects();
                for (var p = 0; p < ps.length; p++) {
                    var arr = manager.getNotificationsOfType(Notification, ps[p]);
                    for (var i = 0; i < arr.length; i++) arr[i].expire();
                }
                var appArr = manager.getNotificationsOfType(Notification, null);
                for (var i = 0; i < appArr.length; i++) appArr[i].expire();
            } catch (e) { errors.push("notifications: " + e); }
            try {
                var windows = java.awt.Window.getWindows();
                for (var i = 0; i < windows.length; i++) {
                    var w = windows[i];
                    if (!w.isShowing() || !(w instanceof javax.swing.JFrame)) continue;
                    var lp = w.getLayeredPane();
                    var comps = lp.getComponents();
                    for (var j = 0; j < comps.length; j++) {
                        if (comps[j].getClass().getName().indexOf("Balloon") >= 0) { comps[j].setVisible(false); lp.remove(comps[j]); }
                    }
                    lp.repaint();
                }
            } catch (e) { errors.push("balloons: " + e); }
            try { com.intellij.diagnostic.MessagePool.getInstance().clearErrors(); } catch (e) { errors.push("message pool: " + e); }
            errors.join("; ");
            """,
            runInEdt = true,
        )
        check(errors.isEmpty()) { "could not clear notifications: $errors" }
        Thread.sleep(300)
    }

    protected fun showOnlyToolWindow(id: String?, width: Int = 0) {
        runJs(
            """
            var twm = com.intellij.openapi.wm.ToolWindowManager.getInstance($PROJECT);
            var ids = twm.getToolWindowIds();
            for (var i = 0; i < ids.length; i++) {
                var tw = twm.getToolWindow(ids[i]);
                if (tw != null && tw.isVisible() && ids[i] != ${js(id ?: "")}) tw.hide(null);
            }
            if (${js(id ?: "")} != "") {
                var tw = twm.getToolWindow(${js(id ?: "")});
                if (tw == null) throw "no tool window " + ${js(id ?: "")};
                tw.show(null);
            }
            """,
            runInEdt = true,
        )
        Thread.sleep(600)
        if (id != null && width > 0) {
            runJs(
                """
                var tw = com.intellij.openapi.wm.ToolWindowManager.getInstance($PROJECT).getToolWindow(${js(id)});
                var delta = $width - tw.getComponent().getWidth();
                if (delta != 0) tw.stretchWidth(delta);
                """,
                runInEdt = true,
            )
            Thread.sleep(400)
        }
    }

    // =========================================================================
    // Editor
    // =========================================================================

    protected fun openFile(relativePath: String) {
        runJs(
            """
            var vf = com.intellij.openapi.vfs.LocalFileSystem.getInstance().refreshAndFindFileByPath(${js(File(projectDir, relativePath).absolutePath)});
            com.intellij.openapi.fileEditor.FileEditorManager.getInstance($PROJECT).openFile(vf, true);
            """,
            runInEdt = true,
        )
        Thread.sleep(1200)
        focusEditor()
    }

    /** Puts the file's text back to the sample's, after a test that typed into it. */
    protected fun resetFile(relativePath: String) {
        val text = Base64.getEncoder().encodeToString(SampleProject.text(relativePath).toByteArray())
        runJs(
            """
            var vf = com.intellij.openapi.vfs.LocalFileSystem.getInstance().refreshAndFindFileByPath(${js(File(projectDir, relativePath).absolutePath)});
            var doc = com.intellij.openapi.fileEditor.FileDocumentManager.getInstance().getDocument(vf);
            var text = new java.lang.String(java.util.Base64.getDecoder().decode("$text"), "UTF-8");
            if (!doc.getText().equals(text)) {
                com.intellij.openapi.command.WriteCommandAction.runWriteCommandAction($PROJECT, new java.lang.Runnable({
                    run: function() { doc.setText(text); }
                }));
            }
            """,
            runInEdt = true,
            writes = true,
        )
    }

    protected fun closeAllEditors() {
        runJs(
            """
            var fem = com.intellij.openapi.fileEditor.FileEditorManager.getInstance($PROJECT);
            var files = fem.getOpenFiles();
            for (var i = 0; i < files.length; i++) fem.closeFile(files[i]);
            """,
            runInEdt = true,
        )
        Thread.sleep(300)
    }

    protected fun focusEditor() {
        runJs("$EDITOR.getContentComponent().requestFocusInWindow();", runInEdt = true)
        Thread.sleep(200)
    }

    /** Moves the caret to [text]'s [occurrence]-th match (0-based), plus [offsetInMatch], and scrolls to it. */
    protected fun moveCaretTo(text: String, offsetInMatch: Int = 0, occurrence: Int = 0) {
        val ok = callJs<Boolean>(
            """
            var editor = $EDITOR;
            var docText = editor.getDocument().getText();
            var idx = -1;
            for (var n = 0; n <= $occurrence; n++) {
                idx = docText.indexOf(${js(text)}, idx + 1);
                if (idx < 0) break;
            }
            if (idx >= 0) {
                editor.getCaretModel().moveToOffset(idx + $offsetInMatch);
                editor.getSelectionModel().removeSelection();
                editor.getScrollingModel().scrollToCaret(com.intellij.openapi.editor.ScrollType.MAKE_VISIBLE);
            }
            idx >= 0;
            """,
            runInEdt = true,
        )
        check(ok) { "\"$text\" (occurrence $occurrence) is not in the editor" }
        Thread.sleep(200)
    }

    /** Scrolls the editor to its first line. */
    protected fun scrollToTop() {
        runJs("$EDITOR.getScrollingModel().scrollVertically(0);", runInEdt = true)
        Thread.sleep(200)
    }

    /** Inserts [insert] right after [text]'s first match, as an edit nobody saves; [resetFile] undoes it. */
    protected fun insertAfter(text: String, insert: String) {
        val ok = callJs<Boolean>(
            """
            var editor = $EDITOR;
            var doc = editor.getDocument();
            var idx = doc.getText().indexOf(${js(text)});
            if (idx >= 0) {
                com.intellij.openapi.command.WriteCommandAction.runWriteCommandAction($PROJECT, new java.lang.Runnable({
                    run: function() { doc.insertString(idx + ${text.length}, ${js(insert)}); }
                }));
            }
            idx >= 0;
            """,
            runInEdt = true,
            writes = true,
        )
        check(ok) { "\"$text\" is not in the editor" }
    }

    /** Scrolls the editor so that [line] (1-based) is the first one shown. */
    protected fun scrollToLine(line: Int) {
        runJs(
            """
            var editor = $EDITOR;
            var y = editor.logicalPositionToXY(new com.intellij.openapi.editor.LogicalPosition(${line - 1}, 0)).y;
            editor.getScrollingModel().disableAnimation();
            editor.getScrollingModel().scrollVertically(y);
            editor.getScrollingModel().enableAnimation();
            """,
            runInEdt = true,
        )
        Thread.sleep(200)
    }

    /** Folds the region that starts at [text]'s first match. */
    protected fun collapseFoldAt(text: String) {
        val ok = callJs<Boolean>(
            """
            var editor = $EDITOR;
            var start = editor.getDocument().getText().indexOf(${js(text)});
            var regions = start < 0 ? [] : editor.getFoldingModel().getAllFoldRegions();
            var target = null;
            for (var i = 0; i < regions.length; i++) {
                var r = regions[i];
                if (r.getStartOffset() >= start && r.getStartOffset() <= start + ${text.length} && (target == null || r.getStartOffset() < target.getStartOffset())) target = r;
            }
            if (target != null) {
                editor.getFoldingModel().runBatchFoldingOperation(new java.lang.Runnable({ run: function() { target.setExpanded(false); } }));
            }
            target != null;
            """,
            runInEdt = true,
        )
        check(ok) { "no fold region at \"$text\"" }
    }

    /** Shows the folding outline all the time, not only while the pointer is over the gutter. */
    protected fun showFoldingOutline(showIntentionBulb: Boolean = true) {
        runJs(
            """
            var s = com.intellij.openapi.editor.ex.EditorSettingsExternalizable.getInstance();
            s.setFoldingOutlineShown(true);
            try { s.setFoldingOutlineShownOnlyOnHover(false); } catch (e) {}
            s.setShowIntentionBulb($showIntentionBulb);
            com.intellij.openapi.editor.EditorFactory.getInstance().refreshAllEditors();
            """,
            runInEdt = true,
        )
    }

    /** Screen point, in points, of the middle of [text]'s match in the editor, or just after it with [after]. */
    protected fun editorPointOf(text: String, occurrence: Int = 0, after: Boolean = false): Pair<Int, Int> {
        val p = callJs<String>(
            """
            (function() {
            var editor = $EDITOR;
            var docText = editor.getDocument().getText();
            var idx = -1;
            for (var n = 0; n <= $occurrence; n++) {
                idx = docText.indexOf(${js(text)}, idx + 1);
                if (idx < 0) break;
            }
            if (idx < 0) return "";
            var a = editor.offsetToXY(idx);
            var b = editor.offsetToXY(idx + ${text.length});
            var loc = editor.getContentComponent().getLocationOnScreen();
            var x = $after ? b.x + 4 : (a.x + b.x) / 2;
            return java.lang.Math.round(loc.x + x) + "," + java.lang.Math.round(loc.y + a.y + editor.getLineHeight() / 2);
            })();
            """,
            runInEdt = true,
        )
        check(p.isNotEmpty()) { "\"$text\" (occurrence $occurrence) is not in the editor" }
        val (x, y) = p.split(",").map { it.trim().toInt() }
        return x to y
    }

    /** Moves the pointer onto [text] and leaves it there, so its tooltip shows. */
    protected fun hover(text: String, occurrence: Int = 0) {
        val (x, y) = editorPointOf(text, occurrence)
        val awt = Robot()
        awt.mouseMove(x - 3, y)
        Thread.sleep(100)
        awt.mouseMove(x, y)
    }

    /** Right-clicks just after [text], so the menu opens beside it instead of over it. */
    protected fun rightClickAfter(text: String, occurrence: Int = 0) {
        val (x, y) = editorPointOf(text, occurrence, after = true)
        val awt = Robot()
        awt.mouseMove(x, y)
        Thread.sleep(200)
        awt.mousePress(InputEvent.BUTTON3_DOWN_MASK)
        awt.mouseRelease(InputEvent.BUTTON3_DOWN_MASK)
        Thread.sleep(800)
    }

    /** Runs the action with the editor's data context, as its shortcut would. */
    protected fun runEditorAction(actionId: String) {
        runJs(
            """
            var editor = $EDITOR;
            var action = com.intellij.openapi.actionSystem.ActionManager.getInstance().getAction(${js(actionId)});
            var ctx = com.intellij.ide.DataManager.getInstance().getDataContext(editor.getContentComponent());
            com.intellij.openapi.actionSystem.ex.ActionUtil.invokeAction(action, ctx, "EditorPopup", null, null);
            """,
            runInEdt = true,
        )
    }

    /** Runs the editor action [actionId] and returns what it put on the clipboard; fails if it put nothing there. */
    protected fun copiedBy(actionId: String): String {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        val saved = clipboard.getContents(null)
        val sentinel = "nothing copied by $actionId"
        try {
            clipboard.setContents(StringSelection(sentinel), null)
            runEditorAction(actionId)
            Thread.sleep(500)
            check(clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) { "$actionId copied no text" }
            val text = clipboard.getData(DataFlavor.stringFlavor) as String
            check(text != sentinel) { "$actionId copied nothing" }
            return text
        } finally {
            // A failure to restore must not hide the copy check's own failure.
            if (saved != null) runCatching { clipboard.setContents(saved, null) }
        }
    }

    /** Waits until the daemon has marked a problem of [severity] (`ERROR`, `WARNING`) in the selected editor. */
    protected fun waitForHighlight(severity: String) {
        waitFor(Duration.ofSeconds(30), Duration.ofMillis(500), "a $severity highlight") {
            callJs(
                """
                var doc = $EDITOR.getDocument();
                !com.intellij.codeInsight.daemon.impl.DaemonCodeAnalyzerImpl.getHighlights(
                    doc, com.intellij.lang.annotation.HighlightSeverity.$severity, $PROJECT).isEmpty();
                """,
                runInEdt = true,
            )
        }
    }

    /**
     * Runs [show], then waits until a popup, tooltip or menu that was not there before is showing: a window besides the
     * IDE frame, or a component on the frame's popup layer. Fails if none appears, so a capture never saves a plain
     * editor in place of the popup it is meant to show. It compares identities, not counts, because opening one popup
     * can close another (Show Error Description hides the light bulb).
     */
    protected fun expectPopup(what: String, show: () -> Unit) {
        val before = popupIds()
        show()
        waitFor(Duration.ofSeconds(10), Duration.ofMillis(300), what) { (popupIds() - before).isNotEmpty() }
        Thread.sleep(600) // let it finish painting
    }

    private fun popupIds(): Set<String> = callJs<String>(
        """
        var ids = [];
        var windows = java.awt.Window.getWindows();
        for (var i = 0; i < windows.length; i++) {
            var w = windows[i];
            if (!w.isShowing()) continue;
            if (w.getClass().getSimpleName() == "IdeFrameImpl") {
                var lp = w.getLayeredPane();
                var comps = lp.getComponents();
                for (var j = 0; j < comps.length; j++) {
                    if (comps[j].isShowing() && lp.getLayer(comps[j]) >= javax.swing.JLayeredPane.POPUP_LAYER) {
                        ids.push(java.lang.System.identityHashCode(comps[j]));
                    }
                }
            } else {
                ids.push(java.lang.System.identityHashCode(w));
            }
        }
        ids.join(",");
        """,
        runInEdt = true,
    ).split(",").filter { it.isNotEmpty() }.toSet()

    /** The screen centre of the menu item labelled [text] in any open popup menu, or null. */
    protected fun menuItemPoint(text: String): Pair<Int, Int>? {
        val p = callJs<String>(
            """
            var windows = java.awt.Window.getWindows();
            var result = "";
            function scan(c) {
                var n = c.getComponentCount();
                for (var j = 0; j < n; j++) {
                    var ch = c.getComponent(j);
                    if (ch instanceof javax.swing.JMenuItem && ch.isShowing() && ${js(text)}.equals(ch.getText())) return ch;
                    if (ch instanceof java.awt.Container) { var f = scan(ch); if (f != null) return f; }
                }
                return null;
            }
            for (var i = 0; i < windows.length && result == ""; i++) {
                if (!windows[i].isShowing()) continue;
                var m = scan(windows[i]);
                if (m != null) {
                    var l = m.getLocationOnScreen();
                    result = java.lang.Math.round(l.x + m.getWidth() / 2) + "," + java.lang.Math.round(l.y + m.getHeight() / 2);
                }
            }
            result;
            """,
            runInEdt = true,
        )
        if (p.isEmpty()) return null
        val (x, y) = p.split(",").map { it.trim().toInt() }
        return x to y
    }

    /** Clicks the first showing component, in any window, whose text is [text]. */
    protected fun clickText(text: String) {
        val p = callJs<String>(
            """
            function find(c) {
                if (c.isShowing()) {
                    // JLabel and buttons have getText; an editor tab (TabLabel) keeps its text in its TabInfo.
                    try { if (${js(text)}.equals(String(c.getText()))) return c; } catch (e) {}
                    try { if (${js(text)}.equals(String(c.getInfo().getText()))) return c; } catch (e) {}
                }
                if (c instanceof java.awt.Container) {
                    var kids = c.getComponents();
                    for (var k = 0; k < kids.length; k++) { var f = find(kids[k]); if (f != null) return f; }
                }
                return null;
            }
            var result = "";
            var windows = java.awt.Window.getWindows();
            for (var i = 0; i < windows.length && result == ""; i++) {
                if (!windows[i].isShowing()) continue;
                var m = find(windows[i]);
                if (m != null) {
                    var l = m.getLocationOnScreen();
                    result = java.lang.Math.round(l.x + m.getWidth() / 2) + "," + java.lang.Math.round(l.y + m.getHeight() / 2);
                }
            }
            result;
            """,
            runInEdt = true,
        )
        check(p.isNotEmpty()) { "nothing showing has the text \"$text\"" }
        val (x, y) = p.split(",").map { it.trim().toInt() }
        val awt = Robot()
        awt.mouseMove(x, y)
        awt.mousePress(InputEvent.BUTTON1_DOWN_MASK)
        awt.mouseRelease(InputEvent.BUTTON1_DOWN_MASK)
        Thread.sleep(800)
        parkMouse()
    }

    protected fun hoverMenuItem(text: String) {
        val (x, y) = menuItemPoint(text) ?: error("no menu item \"$text\" is showing")
        Robot().mouseMove(x, y)
        Thread.sleep(900)
    }

    protected fun pressKey(keyCode: Int) {
        ideFrame.keyboard { key(keyCode) }
    }

    protected fun type(text: String) {
        ideFrame.keyboard { enterText(text) }
    }


    companion object {
        /** Gap between the window and the edge of the screen area the menu bar and Dock leave free. */
        const val FRAME_MARGIN = 20
        const val INSET = 10
        const val FRAME_WIDTH = 1920 + 2 * INSET
        const val FRAME_HEIGHT = 1080 + 2 * INSET
        const val IDE_ZOOM = 1.5

        /** Name of the sample project's folder, and so of the project. */
        const val PROJECT_NAME = "acme-gateway"

        /**
         * Rhino: the sample project. Not simply the first open project: from 2026.1 the welcome screen is a frame with
         * a project of its own.
         */
        const val PROJECT = "(function() { var ps = com.intellij.openapi.project.ProjectManager.getInstance().getOpenProjects(); " +
            "for (var i = 0; i < ps.length; i++) if (ps[i].getName() == \"$PROJECT_NAME\") return ps[i]; return null; })()"

        /** Rhino: the selected text editor. */
        const val EDITOR = "com.intellij.openapi.fileEditor.FileEditorManager.getInstance($PROJECT).getSelectedTextEditor()"

        /** [value] as a Rhino string literal. */
        fun js(value: String): String = buildString {
            append('"')
            for (c in value) {
                when {
                    c == '"' -> append("\\\"")
                    c == '\\' -> append("\\\\")
                    c == '\n' -> append("\\n")
                    c.code < 0x20 || c.code > 0x7e -> append("\\u%04x".format(c.code))
                    else -> append(c)
                }
            }
            append('"')
        }
    }
}
