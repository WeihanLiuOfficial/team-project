package app;

import data_access.HttpPhotoImageLoader;
import data_access.JsonJournalDataAccess;
import data_access.MarsPhotoDataAccess;

import interface_adapter.mars_journal.JournalController;
import interface_adapter.mars_journal.JournalPresenter;
import interface_adapter.mars_journal.JournalViewModel;

import use_case.mars_journal.LoadJournalInteractor;
import use_case.mars_journal.SaveAnnotationInteractor;
import use_case.mars_journal.SearchPhotosInteractor;

import view.MarsJournalView;

import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Standalone composition root for Member 2; accepts an optional journal file path. */
public final class MarsJournalApplication {
    private MarsJournalApplication() {}

    /** Launches the standalone journal window, optionally using the first argument as its file path. */
    public static void main(String[] args) {
        Path journalFile =
                args.length == 0
                        ? Path.of(
                                System.getProperty("user.home"),
                                ".astroplan",
                                "research-journal.json")
                        : Path.of(args[0]);
        SwingUtilities.invokeLater(
                () -> {
                    JournalViewModel model = new JournalViewModel();
                    JournalPresenter presenter = new JournalPresenter(model);
                    JsonJournalDataAccess storage = new JsonJournalDataAccess(journalFile);
                    JournalController controller =
                            new JournalController(
                                    new SearchPhotosInteractor(
                                            new MarsPhotoDataAccess(), presenter),
                                    new SaveAnnotationInteractor(storage, presenter),
                                    new LoadJournalInteractor(storage, presenter),
                                    presenter);
                    MarsJournalView view =
                            new MarsJournalView(controller, model, new HttpPhotoImageLoader());
                    JFrame frame = new JFrame("AstroPlan - Mars Research Journal");
                    frame.setContentPane(view);
                    frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
                    frame.setSize(1150, 780);
                    frame.setMinimumSize(new Dimension(1000, 680));
                    frame.setLocationRelativeTo(null);
                    frame.addWindowListener(
                            new WindowAdapter() {
                                @Override
                                public void windowClosing(WindowEvent event) {
                                    if (view.confirmDiscard()) {
                                        view.disposeView();
                                        frame.dispose();
                                    }
                                }
                            });
                    frame.setVisible(true);
                    view.loadJournal();
                });
    }
}
