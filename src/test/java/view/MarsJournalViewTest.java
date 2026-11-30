package view;

import entity.JournalEntry;
import entity.MissionObservation;
import entity.ResearchAnnotation;
import interface_adapter.mars_journal.JournalController;
import interface_adapter.mars_journal.JournalPresenter;
import interface_adapter.mars_journal.JournalViewModel;
import org.junit.jupiter.api.Test;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class MarsJournalViewTest {
    @Test
    void displaysSavedNotesAndSavesThroughControllerOffEdt() throws Exception {
        JournalViewModel model = new JournalViewModel();
        JournalPresenter presenter = new JournalPresenter(model);
        MissionObservation photo = new MissionObservation("a", 1, "MAST_LEFT", Instant.EPOCH,
                "https://example.com/a.jpg");
        CountDownLatch saved = new CountDownLatch(1);
        AtomicReference<String> written = new AtomicReference<>();
        JournalController controller = new JournalController((s, c, p) -> { }, (p, n, t) -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            written.set(n);
            presenter.annotationSaved(new JournalEntry(p, new ResearchAnnotation("a", n, t)));
            saved.countDown();
        }, () -> { }, presenter);
        AtomicReference<MarsJournalView> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            MarsJournalView view = new MarsJournalView(controller, model,
                    url -> new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB));
            ref.set(view);
            presenter.journalLoaded(List.of(new JournalEntry(photo,
                    new ResearchAnnotation("a", "previous notes", List.of("rocks")))));
            JTextArea notes = (JTextArea) find(view, "notes");
            assertEquals("previous notes", notes.getText());
            notes.setText("updated notes");
            ((JButton) find(view, "save")).doClick();
        });
        assertTrue(saved.await(5, TimeUnit.SECONDS));
        assertEquals("updated notes", written.get());
        SwingUtilities.invokeAndWait(() -> ref.get().disposeView());
    }

    @Test
    void failedOperationDoesNotEraseNotesAndDisposedViewIgnoresUpdates() throws Exception {
        JournalViewModel model = new JournalViewModel();
        JournalPresenter presenter = new JournalPresenter(model);
        SwingUtilities.invokeAndWait(() -> {
            MarsJournalView view = new MarsJournalView(new JournalController((s,c,p) -> { },
                    (p,n,t) -> { }, () -> { }, presenter), model,
                    url -> { throw new java.io.IOException("offline"); });
            JTextArea notes = (JTextArea) find(view, "notes");
            notes.setText("unsaved text");
            presenter.failed("disk unavailable");
            assertEquals("unsaved text", notes.getText());
            assertEquals("disk unavailable", ((JLabel) find(view, "status")).getText());
            view.disposeView();
            presenter.failed("later");
            assertEquals("disk unavailable", ((JLabel) find(view, "status")).getText());
        });
    }

    @Test
    void failedSearchKeepsPaginationBoundToDisplayedResults() throws Exception {
        JournalViewModel model = new JournalViewModel();
        JournalPresenter presenter = new JournalPresenter(model);
        AtomicReference<String> request = new AtomicReference<>();
        MissionObservation photo = new MissionObservation("a", 1, "MAST_LEFT", Instant.EPOCH,
                "https://example.com/a.jpg");
        JournalController controller = new JournalController((sol, camera, page) -> {
            request.set(sol + ":" + page);
            presenter.searchSucceeded(new use_case.mars_journal.PhotoPage(List.of(photo), true), page);
        }, (p,n,t) -> { }, () -> { }, presenter);
        AtomicReference<MarsJournalView> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new MarsJournalView(controller, model,
                url -> new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB))));
        click(ref.get(), "Search photos");
        awaitEnabled(ref.get(), "Search photos");
        SwingUtilities.invokeAndWait(() -> {
            javax.swing.JTextField input = (javax.swing.JTextField) findField(ref.get());
            input.setText("bad sol");
        });
        click(ref.get(), "Search photos");
        awaitEnabled(ref.get(), "Search photos");
        click(ref.get(), "Next page");
        awaitEnabled(ref.get(), "Search photos");
        assertEquals("1000:1", request.get());
        SwingUtilities.invokeAndWait(() -> ref.get().disposeView());
    }

    @Test
    void reselectingFailedImageShowsUnavailableRatherThanLoading() throws Exception {
        JournalViewModel model = new JournalViewModel();
        JournalPresenter presenter = new JournalPresenter(model);
        AtomicReference<MarsJournalView> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            MarsJournalView view = new MarsJournalView(new JournalController((s,c,p) -> { },
                    (p,n,t) -> { }, () -> { }, presenter), model,
                    url -> { throw new java.io.IOException("offline"); });
            ref.set(view);
            presenter.searchSucceeded(new use_case.mars_journal.PhotoPage(List.of(
                    new MissionObservation("a", 1, "MAST_LEFT", Instant.EPOCH,
                            "https://example.com/a.jpg"),
                    new MissionObservation("b", 1, "MAST_LEFT", Instant.EPOCH,
                            "https://example.com/b.jpg")), false), 0);
        });
        boolean[] failed = {false};
        for (int i = 0; i < 200 && !failed[0]; i++) {
            SwingUtilities.invokeAndWait(() -> failed[0] = hasLabel(ref.get(), "Image unavailable"));
            if (!failed[0]) { Thread.sleep(10); }
        }
        assertTrue(failed[0]);
        SwingUtilities.invokeAndWait(() -> {
            javax.swing.JList<?> list = (javax.swing.JList<?>) find(ref.get(), "photos");
            list.setSelectedIndex(1);
            list.setSelectedIndex(0);
            assertTrue(hasLabel(ref.get(), "Image unavailable"));
            ref.get().disposeView();
        });
    }

    private static boolean hasLabel(Container parent, String prefix) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JLabel && ((JLabel) child).getText() != null
                    && ((JLabel) child).getText().startsWith(prefix)) { return true; }
            if (child instanceof Container && hasLabel((Container) child, prefix)) { return true; }
        }
        return false;
    }

    private static Component findField(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof javax.swing.JTextField) { return child; }
            if (child instanceof Container) {
                Component result = findField((Container) child);
                if (result != null) { return result; }
            }
        }
        return null;
    }

    private static JButton button(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton && text.equals(((JButton) child).getText())) {
                return (JButton) child;
            }
            if (child instanceof Container) {
                JButton result = button((Container) child, text);
                if (result != null) { return result; }
            }
        }
        return null;
    }

    private static void click(Container view, String text) throws Exception {
        SwingUtilities.invokeAndWait(() -> button(view, text).doClick());
    }

    private static void awaitEnabled(Container view, String text) throws Exception {
        boolean[] enabled = {false};
        for (int i = 0; i < 200 && !enabled[0]; i++) {
            SwingUtilities.invokeAndWait(() -> enabled[0] = button(view, text).isEnabled());
            if (!enabled[0]) { Thread.sleep(10); }
        }
        assertTrue(enabled[0], "Operation did not finish");
    }

    private static Component find(Container parent, String name) {
        for (Component child : parent.getComponents()) {
            if (name.equals(child.getName())) { return child; }
            if (child instanceof Container) {
                Component result = find((Container) child, name);
                if (result != null) { return result; }
            }
        }
        return null;
    }
}
