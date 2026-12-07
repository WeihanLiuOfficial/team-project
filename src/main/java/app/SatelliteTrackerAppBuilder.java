package app;

import data_access.CachingPassDataAccessObject;
import data_access.JsonReminderDataAccessObject;
import data_access.N2yoPassDataAccessObject;
import interface_adapter.add_reminder.ReminderController;
import interface_adapter.add_reminder.ReminderPresenter;
import interface_adapter.add_reminder.ReminderViewModel;
import interface_adapter.predict_passes.PredictPassesController;
import interface_adapter.predict_passes.PredictPassesPresenter;
import interface_adapter.predict_passes.PredictPassesViewModel;
import use_case.add_reminder.AddReminderInteractor;
import use_case.predict_passes.PredictPassesDataAccessInterface;
import use_case.predict_passes.PredictPassesInteractor;
import view.ReminderView;
import view.SatelliteTrackerView;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

/** Composition root: creates and connects the satellite feature's concrete objects. */
public final class SatelliteTrackerAppBuilder {
    private SatelliteTrackerAppBuilder() {}

    /** Builds the satellite window with cached predictions and persistent reminders. */
    public static JFrame build(String apiKey, Path reminderFile, Clock clock, ZoneId displayZone) {
        PredictPassesDataAccessInterface predictions = new CachingPassDataAccessObject(
                new N2yoPassDataAccessObject(apiKey), clock, Duration.ofMinutes(5));
        PredictPassesViewModel predictionModel = new PredictPassesViewModel();
        PredictPassesPresenter predictionPresenter =
                new PredictPassesPresenter(predictionModel, displayZone);
        PredictPassesController predictionController = new PredictPassesController(
                new PredictPassesInteractor(predictions, predictionPresenter), predictionPresenter);

        ReminderViewModel reminderModel = new ReminderViewModel();
        ReminderPresenter reminderPresenter = new ReminderPresenter(reminderModel, displayZone);
        ReminderController reminderController = new ReminderController(new AddReminderInteractor(
                new JsonReminderDataAccessObject(reminderFile), reminderPresenter, clock));
        ReminderView reminderView = new ReminderView(reminderController, reminderModel,
                reminderFile.toAbsolutePath().toString(), displayZone.getId());
        JTabbedPane tabs = new JTabbedPane();
        SatelliteTrackerView predictionView = new SatelliteTrackerView(
                predictionController, predictionModel, displayZone, selection -> {
                    if (reminderView.addSelection(selection)) {
                        tabs.setSelectedComponent(reminderView);
                    }
                });
        tabs.addTab("Find passes", predictionView);
        tabs.addTab("My Session", reminderView);

        JFrame frame = new JFrame("Satellite Tracker");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(tabs);
        frame.setSize(1200, 760);
        frame.setMinimumSize(new Dimension(950, 650));
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                reminderView.startMonitoring();
            }

            @Override
            public void windowClosed(WindowEvent event) {
                predictionView.disposeView();
                reminderView.disposeView();
            }
        });
        return frame;
    }
}
