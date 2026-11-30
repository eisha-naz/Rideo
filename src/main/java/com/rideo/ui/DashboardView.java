package com.rideo.ui;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.model.IncidentStatus;
import com.rideo.model.PlatformSettings;
import com.rideo.model.Ride;
import com.rideo.model.RideStatus;
import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.pattern.strategy.StrategyRegistry;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Anim;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Role-aware overview dashboard presenting live KPIs, active policy summary,
 * upcoming campus rides, and quick navigation shortcuts.
 */
public final class DashboardView {

    private DashboardView() {
    }

    /**
     * Builds the dashboard page for the logged-in user.
     *
     * @param user current user
     * @param navigate callback to switch sidebar tabs
     * @return dashboard root node
     */
    public static Node build(User user, Consumer<String> navigate) {
        ServiceRegistry reg = ServiceRegistry.get();
        PlatformSettings settings = reg.governance().getPlatformSettings();

        String firstName = user.getName().contains(" ")
            ? user.getName().substring(0, user.getName().indexOf(' '))
            : user.getName();

        Label hello = new Label("Welcome back, " + firstName);
        hello.getStyleClass().add("h1");
        Label sub = new Label(user.getRole().getLabel() + " • " + user.getCampus()
            + " (" + user.getDepartment() + ")");
        sub.getStyleClass().add("sub");

        // Announcement Banner
        FontIcon meg = new FontIcon("fth-shield");
        meg.setIconColor(javafx.scene.paint.Color.web("#6EE7B7"));
        meg.setIconSize(16);
        Label annLbl = new Label(settings.getAnnouncementBanner());
        annLbl.setWrapText(true);
        annLbl.setStyle("-fx-text-fill: #EAF2FF; -fx-font-size: 12.5px;");
        HBox banner = new HBox(10, meg, annLbl);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("banner");

        // Compute Live KPIs
        List<Ride> openRides = reg.rides().searchRides("", "", 1, 0);
        List<Booking> myBookings = reg.bookings().getPassengerBookings(user.getId());
        long activeBookings = myBookings.stream()
            .filter(b -> b.getStatus() == BookingStatus.REQUESTED
                || b.getStatus() == BookingStatus.ACCEPTED
                || b.getStatus() == BookingStatus.ONGOING)
            .count();

        Label[] v1 = new Label[1], v2 = new Label[1], v3 = new Label[1], v4 = new Label[1];
        VBox stat1 = UiComponents.statCard("Open Campus Rides", "0", "fth-navigation", v1);
        VBox stat2 = UiComponents.statCard("My Active Bookings", "0", "fth-bookmark", v2);

        int thirdTarget;
        VBox stat3;
        if (user.getRole() == Role.ADMIN) {
            thirdTarget = (int) reg.community().getAllIncidents().stream()
                .filter(i -> i.getStatus() == IncidentStatus.OPEN || i.getStatus() == IncidentStatus.UNDER_REVIEW)
                .count();
            stat3 = UiComponents.statCard("Open Disputes", "0", "fth-alert-circle", v3);
        } else if (user.getRole() == Role.DRIVER) {
            thirdTarget = reg.bookings().getPendingDriverRequests(user.getId()).size();
            stat3 = UiComponents.statCard("Pending Seat Requests", "0", "fth-clock", v3);
        } else {
            thirdTarget = (int) reg.rides().getAllRides().stream()
                .filter(r -> r.getStatus() == RideStatus.COMPLETED).count();
            stat3 = UiComponents.statCard("Completed Campus Trips", "0", "fth-check-circle", v3);
        }

        String fourthTitle = (user.getRole() == Role.ADMIN) ? "Registered Users" : "Trust Score (★ x100)";
        int fourthTarget = (user.getRole() == Role.ADMIN)
            ? reg.auth().listAllUsers().size()
            : (int) Math.round(user.getRatingAverage() * 100);
        VBox stat4 = UiComponents.statCard(fourthTitle, "0", "fth-award", v4);

        HBox statsRow = new HBox(14, stat1, stat2, stat3, stat4);

        // Two-column bottom section: Upcoming Rides + Active Governance Policy & Shortcuts
        VBox upcomingBox = new VBox(10);
        upcomingBox.getStyleClass().add("panel");
        HBox.setHgrow(upcomingBox, Priority.ALWAYS);

        Label upTitle = new Label("Next Departing Rides");
        upTitle.getStyleClass().add("h2");
        Button browseBtn = UiComponents.iconButton("Explore All", "fth-search", "secondary");
        browseBtn.setOnAction(e -> navigate.accept("find"));
        HBox upHead = new HBox(10, upTitle, UiComponents.spacer(), browseBtn);
        upHead.setAlignment(Pos.CENTER_LEFT);
        upcomingBox.getChildren().add(upHead);

        if (openRides.isEmpty()) {
            upcomingBox.getChildren().add(new Label("No open rides right now.") {{
                getStyleClass().add("sub");
            }});
        } else {
            openRides.stream().limit(3).forEach(r -> {
                Label route = new Label(r.getOrigin() + " → " + r.getDestination());
                route.getStyleClass().add("h3");
                Label meta = new Label(UiComponents.DT_FMT.format(r.getDepartureTime())
                    + " • Driver: " + r.getDriver().getName()
                    + " (★ " + r.getDriver().getRatingAverage() + ")"
                    + " • " + r.getAvailableSeats() + " seats left");
                meta.getStyleClass().add("muted");
                VBox left = new VBox(3, route, meta);
                Label price = new Label("PKR " + Math.round(r.getTotalCost() / Math.max(1, r.getTotalSeats())));
                price.getStyleClass().add("gold-text");
                HBox item = new HBox(12, left, UiComponents.spacer(), price, UiComponents.rideBadge(r.getStatus()));
                item.setAlignment(Pos.CENTER_LEFT);
                item.getStyleClass().add("card");
                upcomingBox.getChildren().add(item);
            });
        }

        // Policy & Quick Actions Panel
        VBox policyBox = new VBox(12);
        policyBox.getStyleClass().add("panel");
        policyBox.setPrefWidth(340);

        Label polTitle = new Label("Active Platform Rules");
        polTitle.getStyleClass().add("h2");
        String cancelRule = StrategyRegistry.cancellationPolicy(settings.getActiveCancellationPolicy()).describeRule();
        Label cancelLbl = new Label(cancelRule);
        cancelLbl.setWrapText(true);
        cancelLbl.getStyleClass().add("sub");

        Label costLbl = new Label("Default Cost Strategy: " + settings.getDefaultCostStrategy().getLabel());
        costLbl.getStyleClass().add("gold-text");

        Label maxLbl = new Label("Max Seats / Request: " + settings.getMaxSeatsPerBooking()
            + " • Campus Domain: " + (settings.isRequireNuEmailDomain() ? "@nu.edu.pk Required" : "Open"));
        maxLbl.getStyleClass().add("muted");
        maxLbl.setWrapText(true);

        VBox quickActions = new VBox(8);
        quickActions.setStyle("-fx-padding: 6 0 0 0;");
        if (user.getRole() == Role.DRIVER) {
            Button pub = UiComponents.iconButton("Publish a New Ride", "fth-plus-circle", "primary");
            pub.setMaxWidth(Double.MAX_VALUE);
            pub.setOnAction(e -> navigate.accept("driver"));
            quickActions.getChildren().add(pub);
        } else if (user.getRole() == Role.ADMIN) {
            Button adm = UiComponents.iconButton("Open Admin Governance", "fth-sliders", "primary");
            adm.setMaxWidth(Double.MAX_VALUE);
            adm.setOnAction(e -> navigate.accept("admin"));
            quickActions.getChildren().add(adm);
        }
        Button walletBtn = UiComponents.iconButton("Travel Savings & Receipts", "fth-credit-card", "secondary");
        walletBtn.setMaxWidth(Double.MAX_VALUE);
        walletBtn.setOnAction(e -> navigate.accept("wallet"));
        quickActions.getChildren().add(walletBtn);

        policyBox.getChildren().addAll(polTitle, cancelLbl, costLbl, maxLbl, quickActions);

        HBox bottomRow = new HBox(16, upcomingBox, policyBox);
        VBox page = new VBox(16, hello, sub, banner, statsRow, bottomRow);

        List<Node> animNodes = new ArrayList<>(List.of(hello, sub, banner, statsRow, bottomRow));
        Anim.stagger(animNodes, 40);
        Anim.counter(v1[0], openRides.size());
        Anim.counter(v2[0], (int) activeBookings);
        Anim.counter(v3[0], thirdTarget);
        Anim.counter(v4[0], fourthTarget);
        if (user.getRole() != Role.ADMIN) {
            // Show formatted rating after counter finishes feel
            v4[0].setText(String.format("%.1f ★", user.getRatingAverage()));
        }

        return page;
    }
}
