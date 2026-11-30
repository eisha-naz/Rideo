package com.rideo.ui;

import com.rideo.model.*;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Anim;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

/**
 * Administrator governance panel: users, campus locations, platform policies,
 * open disputes with dustbin-delete animations, and platform-wide metrics.
 */
public final class AdminView {

    private AdminView() {}

    public static Node build(User admin) {
        Label title = new Label("Administrator Governance Panel");
        title.getStyleClass().add("h1");
        Label sub = new Label("Manage users, campus hubs, platform policies, and resolve disputes flagged by riders and drivers.");
        sub.getStyleClass().add("sub");

        ToggleButton tUsers = new ToggleButton("Users");
        ToggleButton tLocations = new ToggleButton("Campus Hubs");
        ToggleButton tPolicy = new ToggleButton("Policies & Settings");
        ToggleButton tDisputes = new ToggleButton("Disputes");
        ToggleGroup tg = new ToggleGroup();
        for (ToggleButton t : List.of(tUsers, tLocations, tPolicy, tDisputes)) {
            t.setToggleGroup(tg);
            t.getStyleClass().add("subtab");
            t.setPrefWidth(195);
        }
        tUsers.setSelected(true);

        HBox tabBar = new HBox(8, tUsers, tLocations, tPolicy, tDisputes);
        tabBar.setAlignment(Pos.CENTER_LEFT);

        StackPane body = new StackPane();
        tg.selectedToggleProperty().addListener((o, was, now) -> {
            if (now == null) { was.setSelected(true); return; }
            body.getChildren().clear();
            if (now == tUsers) body.getChildren().add(buildUsersPanel(admin));
            else if (now == tLocations) body.getChildren().add(buildLocationsPanel(admin));
            else if (now == tPolicy) body.getChildren().add(buildPolicyPanel(admin));
            else body.getChildren().add(buildDisputesPanel(admin));
        });
        body.getChildren().add(buildUsersPanel(admin));

        return new VBox(16, title, sub, tabBar, body);
    }

    // ── Users Panel ──────────────────────────────────────────────────────────
    private static VBox buildUsersPanel(User admin) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(8);

        Runnable reload = () -> {
            list.getChildren().clear();
            for (User u : reg.auth().listAllUsers()) {
                list.getChildren().add(userRow(admin, u, list));
            }
            Anim.stagger(list.getChildren(), 15);
        };
        reload.run();

        return new VBox(12,
            new HBox(10,
                new Label("Registered Platform Users") {{ getStyleClass().add("h2"); }},
                UiComponents.spacer(),
                new Label("Count: " + reg.auth().listAllUsers().size()) {{ getStyleClass().add("gold-text"); }}
            ),
            list
        );
    }

    private static HBox userRow(User admin, User u, VBox list) {
        Label name = new Label(u.getName());
        name.getStyleClass().add("h3");
        Label meta = new Label(u.getRole().getLabel() + " • " + u.getEmail()
            + " • " + u.getCampus() + " • ★ " + u.getRatingAverage()
            + " • " + (u.isActive() ? "Active" : "SUSPENDED"));
        meta.setStyle("-fx-text-fill: " + (u.isActive() ? "#9FB4D6;" : "#FCA5A5;") + " -fx-font-size: 12px;");
        VBox info = new VBox(2, name, meta);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button toggle = UiComponents.iconButton(
            u.isActive() ? "Suspend" : "Reinstate",
            u.isActive() ? "fth-user-x" : "fth-user-check",
            u.isActive() ? "danger-btn" : "secondary"
        );
        toggle.setDisable(u.getRole() == Role.ADMIN);
        toggle.setOnAction(e -> {
            ServiceRegistry.get().auth().toggleUserActive(admin, u.getId());
            Anim.toast(u.isActive() ? "Account Suspended" : "Account Reinstated",
                u.getName() + "'s status changed.", u.isActive() ? "DELETE" : "BOOKING");
            list.getChildren().clear();
            list.getChildren().add(new Label("Refreshing...") {{ getStyleClass().add("muted"); }});
            ServiceRegistry.get().auth().listAllUsers().forEach(us -> list.getChildren().add(userRow(admin, us, list)));
        });

        HBox row = new HBox(12, info, UiComponents.pill(u.getRole().getLabel(), "badge-purple"), toggle);
        row.getStyleClass().add("card");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // ── Campus Locations Panel ───────────────────────────────────────────────
    private static VBox buildLocationsPanel(User admin) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(8);

        Runnable[] reloadArr = new Runnable[1];
        reloadArr[0] = () -> {
            list.getChildren().clear();
            for (CampusLocation loc : reg.governance().getAllLocations()) {
                list.getChildren().add(locationRow(admin, loc, reloadArr, list));
            }
            Anim.stagger(list.getChildren(), 15);
        };
        reloadArr[0].run();

        Button addBtn = UiComponents.iconButton("Add Hub", "fth-plus-circle", "primary");
        addBtn.setOnAction(e -> openLocationModal(admin, null, reloadArr[0]));

        return new VBox(12,
            new HBox(10,
                new Label("Campus & Neighbourhood Hubs") {{ getStyleClass().add("h2"); }},
                UiComponents.spacer(), addBtn),
            list
        );
    }

    private static HBox locationRow(User admin, CampusLocation loc, Runnable[] reloadArr, VBox list) {
        Label name = new Label(loc.getName());
        name.getStyleClass().add("h3");
        Label meta = new Label(loc.getZoneCode() + " • " + loc.getCity()
            + " • " + loc.getDistanceFromMainKm() + " km from campus"
            + (loc.isActive() ? "" : " • INACTIVE"));
        meta.getStyleClass().add("muted");
        VBox info = new VBox(2, name, meta);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button edit = UiComponents.iconButton("Edit", "fth-edit", "secondary");
        edit.setOnAction(e -> openLocationModal(admin, loc, reloadArr[0]));

        Button del = UiComponents.iconButton("", "fth-trash-2", "danger-btn");
        del.setOnAction(e -> {
            HBox row = (HBox) del.getParent();
            Anim.trashDelete(row, () -> {
                ServiceRegistry.get().governance().deleteLocation(admin, loc.getId());
                list.getChildren().remove(row);
                Anim.toast("Hub Deleted", loc.getName() + " removed from campus network.", "DELETE");
            });
        });

        HBox row = new HBox(10, info,
            UiComponents.pill(loc.isActive() ? "Active" : "Inactive",
                loc.isActive() ? "badge-green" : "badge-rose"),
            edit, del);
        row.getStyleClass().add("card");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static void openLocationModal(User admin, CampusLocation existing, Runnable reload) {
        boolean editing = existing != null;
        TextField nameFld = new TextField(editing ? existing.getName() : "");
        nameFld.setPromptText("Location name"); nameFld.getStyleClass().add("field");
        TextField zoneFld = new TextField(editing ? existing.getZoneCode() : "");
        zoneFld.setPromptText("Zone code (e.g. DHA-5)"); zoneFld.getStyleClass().add("field");
        TextField cityFld = new TextField(editing ? existing.getCity() : "Lahore");
        cityFld.setPromptText("City"); cityFld.getStyleClass().add("field");
        TextField distFld = new TextField(editing ? String.valueOf(existing.getDistanceFromMainKm()) : "10.0");
        distFld.setPromptText("Distance km"); distFld.getStyleClass().add("field");
        CheckBox activeCb = new CheckBox("Active (visible in ride origin/destination selectors)");
        activeCb.setSelected(!editing || existing.isActive());
        activeCb.getStyleClass().add("check-box");

        Button save = UiComponents.iconButton(editing ? "Update Hub" : "Add Hub", "fth-save", "primary");
        save.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(10,
            new Label("Name") {{ getStyleClass().add("muted"); }}, nameFld,
            new HBox(10, new VBox(4, new Label("Zone Code") {{ getStyleClass().add("muted"); }}, zoneFld),
                new VBox(4, new Label("City") {{ getStyleClass().add("muted"); }}, cityFld)),
            new Label("Distance from FAST (km)") {{ getStyleClass().add("muted"); }}, distFld,
            activeCb, save
        );
        UiComponents.ModalHandle modal = UiComponents.showModal(editing ? "Edit Hub" : "Add Campus Hub", body, 450);
        save.setOnAction(e -> {
            try {
                double dist = Double.parseDouble(distFld.getText().trim());
                ServiceRegistry.get().governance().saveLocation(admin,
                    editing ? existing.getId() : null,
                    nameFld.getText(), zoneFld.getText(), cityFld.getText(), dist, activeCb.isSelected());
                modal.close();
                Anim.toast("Hub Saved", nameFld.getText() + " updated in campus network.", "BOOKING");
                reload.run();
            } catch (Exception ex) {
                Anim.shake(body);
                Anim.toast("Error", ex.getMessage(), "ERROR");
            }
        });
    }

    // ── Policies Panel ───────────────────────────────────────────────────────
    private static VBox buildPolicyPanel(User admin) {
        ServiceRegistry reg = ServiceRegistry.get();
        PlatformSettings s = reg.governance().getPlatformSettings();

        ComboBox<CancellationPolicyType> policyBox = new ComboBox<>();
        policyBox.getItems().addAll(CancellationPolicyType.values());
        policyBox.setValue(s.getActiveCancellationPolicy());
        policyBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<CostStrategyType> stratBox = new ComboBox<>();
        stratBox.getItems().addAll(CostStrategyType.values());
        stratBox.setValue(s.getDefaultCostStrategy());
        stratBox.setMaxWidth(Double.MAX_VALUE);

        Spinner<Integer> maxSeats = new Spinner<>(1, 6, s.getMaxSeatsPerBooking());
        maxSeats.setMaxWidth(Double.MAX_VALUE);

        CheckBox nuDomain = new CheckBox("Require @nu.edu.pk email domain for registration");
        nuDomain.setSelected(s.isRequireNuEmailDomain());
        nuDomain.getStyleClass().add("check-box");

        TextArea bannerFld = new TextArea(s.getAnnouncementBanner());
        bannerFld.setPrefRowCount(2); bannerFld.setWrapText(true);

        Button save = UiComponents.iconButton("Save Platform Settings", "fth-save", "primary");
        save.setMaxWidth(Double.MAX_VALUE);
        save.setOnAction(e -> {
            reg.governance().updatePlatformSettings(admin,
                policyBox.getValue(), stratBox.getValue(),
                maxSeats.getValue(), nuDomain.isSelected(), bannerFld.getText());
            Anim.toast("Settings Saved", "Platform policies updated and active.", "BOOKING");
        });

        VBox panel = new VBox(12,
            new Label("Cancellation Policy") {{ getStyleClass().add("muted"); }}, policyBox,
            new Label("Default Cost-Sharing Strategy") {{ getStyleClass().add("muted"); }}, stratBox,
            new Label("Max Seats Per Booking Request") {{ getStyleClass().add("muted"); }}, maxSeats,
            nuDomain,
            new Label("Announcement Banner") {{ getStyleClass().add("muted"); }}, bannerFld,
            save
        );
        panel.getStyleClass().add("panel");
        return new VBox(12,
            new Label("Platform Policies & Settings") {{ getStyleClass().add("h2"); }},
            new Label("Changes apply immediately to all new bookings and registration attempts.") {{
                getStyleClass().add("sub");
            }},
            panel
        );
    }

    // ── Disputes Panel ───────────────────────────────────────────────────────
    private static VBox buildDisputesPanel(User admin) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(10);

        Runnable[] reloadArr = new Runnable[1];
        reloadArr[0] = () -> {
            list.getChildren().clear();
            var incidents = reg.community().getAllIncidents();
            if (incidents.isEmpty()) {
                list.getChildren().add(UiComponents.emptyState(
                    "fth-shield", "No Incidents Reported", "Platform is running smoothly."));
            } else {
                for (Incident inc : incidents) {
                    list.getChildren().add(disputeCard(admin, inc, reloadArr));
                }
                Anim.stagger(list.getChildren(), 15);
            }
        };
        reloadArr[0].run();

        return new VBox(12,
            new Label("Incident & Dispute Queue") {{ getStyleClass().add("h2"); }},
            new Label("Resolve, review, or dismiss incidents reported by campus users.") {{
                getStyleClass().add("sub");
            }},
            list
        );
    }

    private static VBox disputeCard(User admin, Incident inc, Runnable[] reloadArr) {
        Label cat = new Label("[" + inc.getCategory() + "]");
        cat.getStyleClass().add("h3");
        Label reporter = new Label("Reported by: " + inc.getReporter().getName()
            + (inc.getAgainstUser() != null ? " against " + inc.getAgainstUser().getName() : ""));
        reporter.getStyleClass().add("sub");
        Label desc = new Label(inc.getDescription());
        desc.setWrapText(true); desc.getStyleClass().add("muted");

        HBox top = new HBox(10, cat, UiComponents.spacer(), UiComponents.incidentBadge(inc.getStatus()));
        top.setAlignment(Pos.CENTER_LEFT);

        HBox actions = new HBox(8);
        if (inc.getStatus() == IncidentStatus.OPEN || inc.getStatus() == IncidentStatus.UNDER_REVIEW) {
            Button resolve = UiComponents.iconButton("Resolve", "fth-check-circle", "primary");
            resolve.setOnAction(e -> openResolveModal(admin, inc, false, reloadArr[0]));
            Button dismiss = UiComponents.iconButton("Dismiss", "fth-slash", "secondary");
            dismiss.setOnAction(e -> openResolveModal(admin, inc, true, reloadArr[0]));
            Button suspend = UiComponents.iconButton("Suspend Reported User", "fth-user-x", "danger-btn");
            suspend.setDisable(inc.getAgainstUser() == null);
            suspend.setOnAction(e -> openResolveModal(admin, inc, false, reloadArr[0]));
            actions.getChildren().addAll(resolve, dismiss, suspend);
        }

        Button delBtn = UiComponents.iconButton("", "fth-trash-2", "danger-btn");
        VBox card = new VBox(8, top, reporter, desc, actions);
        card.getStyleClass().add("card");
        delBtn.setOnAction(e -> Anim.trashDelete(card, () -> {
            inc.setStatus(IncidentStatus.DISMISSED);
            ServiceRegistry.get().community().resolveIncident(admin, inc.getId(), IncidentStatus.DISMISSED,
                "Deleted by administrator.", false);
            reloadArr[0].run();
            Anim.toast("Incident Dismissed", "Removed from dispute queue.", "DELETE");
        }));
        actions.getChildren().add(delBtn);

        return card;
    }

    private static void openResolveModal(User admin, Incident inc, boolean dismiss, Runnable reload) {
        TextArea note = new TextArea();
        note.setPromptText("Resolution note (sent to reporter)...");
        note.setPrefRowCount(3); note.setWrapText(true);

        CheckBox suspendCb = new CheckBox("Suspend the reported user's account");
        suspendCb.getStyleClass().add("check-box");
        suspendCb.setDisable(inc.getAgainstUser() == null);

        IncidentStatus targetStatus = dismiss ? IncidentStatus.DISMISSED : IncidentStatus.RESOLVED;
        Button submit = UiComponents.iconButton(
            dismiss ? "Dismiss Incident" : "Resolve Dispute",
            dismiss ? "fth-slash" : "fth-check-circle",
            dismiss ? "secondary" : "primary"
        );
        submit.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(10,
            new Label("Incident #" + inc.getId() + ": " + inc.getCategory()) {{ getStyleClass().add("h3"); }},
            new Label("Resolution Note") {{ getStyleClass().add("muted"); }},
            note, suspendCb, submit
        );
        UiComponents.ModalHandle modal = UiComponents.showModal("Manage Dispute", body, 440);
        submit.setOnAction(e -> {
            ServiceRegistry.get().community().resolveIncident(
                admin, inc.getId(), targetStatus, note.getText(), suspendCb.isSelected());
            modal.close();
            Anim.toast("Dispute " + targetStatus.getLabel(),
                "Incident #" + inc.getId() + " resolved.", "BOOKING");
            reload.run();
        });
    }
}
