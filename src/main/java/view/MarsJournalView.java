package view;

import entity.JournalEntry;
import entity.MissionObservation;

import interface_adapter.mars_journal.JournalController;
import interface_adapter.mars_journal.JournalViewModel;
import interface_adapter.mars_journal.PhotoImageLoader;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Search and journal panel. Construct and interact with it on the Swing event thread. */
public final class MarsJournalView extends JPanel {
    private final JournalController controller;
    private final JournalViewModel model;
    private final PhotoImageLoader images;
    private final JTextField sol = new JTextField("1000", 6);
    private final JComboBox<String> camera =
            new JComboBox<>(new String[] {"MAST", "NAVCAM", "FHAZ", "RHAZ"});
    private final JButton search = new JButton("Search photos");
    private final JButton journal = new JButton("My research journal");
    private final JButton previous = new JButton("Previous page");
    private final JButton next = new JButton("Next page");
    private final JButton save = new JButton("Save notes / bookmark");
    private final JTextArea notes = new JTextArea(8, 30);
    private final JTextField tags = new JTextField();
    private final JLabel status = new JLabel();
    private final JLabel details = new JLabel("Select a photo");
    private final JLabel preview = new JLabel("Image preview", JLabel.CENTER);
    private final DefaultListModel<MissionObservation> items = new DefaultListModel<>();
    private final JList<MissionObservation> photos = new JList<>(items);
    private final Map<String, ImageIcon> thumbnails = new HashMap<>();
    private final PropertyChangeListener listener;
    private SwingWorker<Void, Void> operation;
    private SwingWorker<Void, Thumbnail> imageWorker;
    private MissionObservation selected;
    private boolean disposed;
    private boolean busy;
    private boolean changing;
    private boolean dirty;
    private int generation;
    private String querySol = "1000";
    private String queryCamera = "MAST";
    private String pendingSol = "1000";
    private String pendingCamera = "MAST";

    /** Creates the journal panel and binds its controls to the supplied controller and view model. */
    public MarsJournalView(
            JournalController controller, JournalViewModel model, PhotoImageLoader images) {
        this.controller = controller;
        this.model = model;
        this.images = images;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel controls = new JPanel();
        controls.add(new JLabel("Curiosity | Sol:"));
        controls.add(sol);
        controls.add(camera);
        controls.add(search);
        controls.add(journal);
        controls.add(previous);
        controls.add(next);
        add(controls, BorderLayout.NORTH);

        photos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        photos.setFixedCellHeight(105);
        photos.setCellRenderer(
                new DefaultListCellRenderer() {
                    @Override
                    public Component getListCellRendererComponent(
                            JList<?> list,
                            Object value,
                            int index,
                            boolean active,
                            boolean focused) {
                        JLabel label =
                                (JLabel)
                                        super.getListCellRendererComponent(
                                                list, value, index, active, focused);
                        MissionObservation photo = (MissionObservation) value;
                        label.setText(
                                "Sol "
                                        + photo.getSol()
                                        + " | "
                                        + photo.getCamera()
                                        + " | "
                                        + photo.getPhotoId());
                        ImageIcon icon = thumbnails.get(photo.getPhotoId());
                        label.setIcon(
                                icon == null
                                        ? null
                                        : new ImageIcon(
                                                icon.getImage()
                                                        .getScaledInstance(
                                                                110, 85, Image.SCALE_SMOOTH)));
                        return label;
                    }
                });
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setName("notes");
        tags.setName("tags");
        save.setName("save");
        status.setName("status");
        photos.setName("photos");
        preview.setPreferredSize(new Dimension(460, 280));
        JPanel editor = new JPanel(new BorderLayout(8, 8));
        editor.add(details, BorderLayout.NORTH);
        editor.add(preview, BorderLayout.CENTER);
        JPanel text = new JPanel(new BorderLayout(4, 4));
        text.add(new JLabel("Research notes"), BorderLayout.NORTH);
        text.add(new JScrollPane(notes), BorderLayout.CENTER);
        JPanel tagPanel = new JPanel(new BorderLayout(4, 4));
        tagPanel.add(
                new JLabel("Tags (comma-separated; edit to add or remove)"), BorderLayout.NORTH);
        tagPanel.add(tags, BorderLayout.CENTER);
        tagPanel.add(save, BorderLayout.SOUTH);
        text.add(tagPanel, BorderLayout.SOUTH);
        editor.add(text, BorderLayout.SOUTH);
        JSplitPane split =
                new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(photos), editor);
        split.setResizeWeight(0.45);
        split.setDividerLocation(480);
        add(split, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(status, BorderLayout.NORTH);
        footer.add(
                new JLabel(
                        "Image source: NASA/JPL-Caltech/MSSS | Metadata and notes saved locally"),
                BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        DocumentListener edits =
                new DocumentListener() {
                    private void changed() {
                        if (!changing) {
                            dirty = true;
                        }
                    }

                    public void insertUpdate(DocumentEvent event) {
                        changed();
                    }

                    public void removeUpdate(DocumentEvent event) {
                        changed();
                    }

                    public void changedUpdate(DocumentEvent event) {
                        changed();
                    }
                };
        notes.getDocument().addDocumentListener(edits);
        tags.getDocument().addDocumentListener(edits);
        photos.addListSelectionListener(
                event -> {
                    if (event.getValueIsAdjusting() || changing || busy) {
                        return;
                    }
                    MissionObservation target = photos.getSelectedValue();
                    if (target == selected) {
                        return;
                    }
                    if (!confirmDiscard()) {
                        changing = true;
                        photos.setSelectedValue(selected, true);
                        changing = false;
                        return;
                    }
                    select(target);
                });
        search.addActionListener(
                event -> {
                    if (!confirmDiscard()) {
                        return;
                    }
                    pendingSol = sol.getText();
                    pendingCamera = (String) camera.getSelectedItem();
                    runOperation(() -> controller.search(pendingSol, pendingCamera, 0));
                });
        journal.addActionListener(event -> loadJournal());
        previous.addActionListener(event -> changePage(-1));
        next.addActionListener(event -> changePage(1));
        save.addActionListener(
                event -> {
                    MissionObservation photo = selected;
                    String textValue = notes.getText();
                    String tagValue = tags.getText();
                    runOperation(() -> controller.save(photo, textValue, tagValue));
                });
        listener =
                event -> {
                    JournalViewModel.State state = (JournalViewModel.State) event.getNewValue();
                    if (SwingUtilities.isEventDispatchThread()) {
                        render(state);
                    } else {
                        SwingUtilities.invokeLater(() -> render(state));
                    }
                };
        model.addListener(listener);
        render(model.getState());
    }

    /** Opens saved journal entries after confirming whether unsaved edits may be discarded. */
    public void loadJournal() {
        if (confirmDiscard()) {
            runOperation(controller::loadJournal);
        }
    }

    private void changePage(int direction) {
        if (confirmDiscard()) {
            int page = model.getState().getPage() + direction;
            pendingSol = querySol;
            pendingCamera = queryCamera;
            runOperation(() -> controller.search(querySol, queryCamera, page));
        }
    }

    /** Used by the window close handler to protect unsaved editor changes. */
    public boolean confirmDiscard() {
        return !dirty
                || JOptionPane.showConfirmDialog(
                                this,
                                "Discard unsaved notes and tags?",
                                "Unsaved changes",
                                JOptionPane.YES_NO_OPTION)
                        == JOptionPane.YES_OPTION;
    }

    private void runOperation(Runnable action) {
        if (busy || disposed) {
            return;
        }
        busy = true;
        updateControls();
        status.setText("Working...");
        operation =
                new SwingWorker<Void, Void>() {
                    @Override
                    protected Void doInBackground() {
                        action.run();
                        return null;
                    }

                    @Override
                    protected void done() {
                        if (disposed) {
                            return;
                        }
                        try {
                            get();
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                        } catch (CancellationException exception) {
                            status.setText("Operation cancelled.");
                        } catch (ExecutionException exception) {
                            status.setText(
                                    "Operation failed. Your editor contents have been retained.");
                            status.setForeground(Color.RED);
                        } finally {
                            busy = false;
                            operation = null;
                            updateControls();
                        }
                    }
                };
        operation.execute();
    }

    private void render(JournalViewModel.State state) {
        if (disposed) {
            return;
        }
        status.setText(state.getMessage());
        status.setForeground(state.isError() ? new Color(170, 30, 30) : Color.DARK_GRAY);
        if (state.getKind() == JournalViewModel.Kind.SEARCH
                || state.getKind() == JournalViewModel.Kind.LOADED) {
            if (state.getKind() == JournalViewModel.Kind.SEARCH) {
                querySol = pendingSol;
                queryCamera = pendingCamera;
            }
            changing = true;
            items.clear();
            for (MissionObservation photo : state.getPhotos()) {
                items.addElement(photo);
            }
            photos.setSelectedIndex(items.isEmpty() ? -1 : 0);
            changing = false;
            thumbnails.clear();
            select(photos.getSelectedValue());
            loadImages(state.getPhotos());
        } else if (state.getKind() == JournalViewModel.Kind.SAVED) {
            select(selected);
        }
        updateControls();
    }

    private void select(MissionObservation photo) {
        selected = photo;
        changing = true;
        JournalEntry entry =
                photo == null ? null : model.getState().getEntries().get(photo.getPhotoId());
        notes.setText(entry == null ? "" : entry.getAnnotation().getNotes());
        tags.setText(entry == null ? "" : String.join(", ", entry.getAnnotation().getTags()));
        details.setText(
                photo == null
                        ? "Select a photo"
                        : "Photo " + photo.getPhotoId() + " | " + photo.getDateTaken());
        changing = false;
        dirty = false;
        updatePreview();
        updateControls();
    }

    private void updateControls() {
        for (Component component : new Component[] {sol, camera, search, journal, photos}) {
            component.setEnabled(!busy);
        }
        boolean editable = !busy && selected != null;
        notes.setEnabled(editable);
        tags.setEnabled(editable);
        save.setEnabled(editable);
        JournalViewModel.State state = model.getState();
        previous.setEnabled(!busy && !state.isJournal() && state.getPage() > 0);
        next.setEnabled(!busy && !state.isJournal() && state.hasMore());
    }

    private void updatePreview() {
        ImageIcon icon = selected == null ? null : thumbnails.get(selected.getPhotoId());
        preview.setIcon(icon);
        if (selected == null) {
            preview.setText("Select a photo");
        } else if (icon != null) {
            preview.setText("");
        } else if (thumbnails.containsKey(selected.getPhotoId())) {
            preview.setText("Image unavailable. You can still edit this photo's notes.");
        } else {
            preview.setText("Loading image (notes remain available)...");
        }
    }

    private void loadImages(List<MissionObservation> page) {
        if (imageWorker != null) {
            imageWorker.cancel(true);
        }
        int currentGeneration = ++generation;
        imageWorker =
                new SwingWorker<Void, Thumbnail>() {
                    @Override
                    protected Void doInBackground() {
                        for (MissionObservation photo : page) {
                            if (isCancelled()) {
                                break;
                            }
                            try {
                                BufferedImage image = images.load(photo.getImageUrl());
                                double factor =
                                        Math.min(
                                                460.0 / image.getWidth(),
                                                280.0 / image.getHeight());
                                ImageIcon icon =
                                        new ImageIcon(
                                                image.getScaledInstance(
                                                        Math.max(
                                                                1,
                                                                (int) (image.getWidth() * factor)),
                                                        Math.max(
                                                                1,
                                                                (int) (image.getHeight() * factor)),
                                                        Image.SCALE_SMOOTH));
                                publish(new Thumbnail(photo.getPhotoId(), icon));
                            } catch (InterruptedException exception) {
                                Thread.currentThread().interrupt();
                                break;
                            } catch (Exception exception) {
                                publish(new Thumbnail(photo.getPhotoId(), null));
                            }
                        }
                        return null;
                    }

                    @Override
                    protected void process(List<Thumbnail> chunks) {
                        if (disposed || generation != currentGeneration) {
                            return;
                        }
                        for (Thumbnail thumb : chunks) {
                            thumbnails.put(thumb.id, thumb.icon);
                        }
                        photos.repaint();
                        updatePreview();
                    }
                };
        imageWorker.execute();
    }

    /** Unregisters the state listener and cancels background work when the view closes. */
    public void disposeView() {
        disposed = true;
        generation++;
        model.removeListener(listener);
        if (operation != null) {
            operation.cancel(true);
        }
        if (imageWorker != null) {
            imageWorker.cancel(true);
        }
    }

    private static final class Thumbnail {
        private final String id;
        private final ImageIcon icon;

        private Thumbnail(String id, ImageIcon icon) {
            this.id = id;
            this.icon = icon;
        }
    }
}
