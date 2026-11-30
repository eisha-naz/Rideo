package com.rideo.ui;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.model.Ride;
import com.rideo.model.User;
import com.rideo.pattern.state.BookingState;
import com.rideo.serialization.TripReceipt;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Anim;
import java.time.LocalDateTime;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Displays a user's passenger bookings, 5-stage lifecycle status pipeline,
 * policy-aware cancellation previews, driver reviews, and serialized receipt generation.
 */
public final class BookingsView {

    private BookingsView() {
    }

    /**
     * Builds the My Bookings &amp; Ride History screen.
     *
     * @param user current user
     * @return screen root node
     */
    public static Node build(User user) {
        Label title = new Label("My Bookings & Ride History");
        title.getStyleClass().add("h1");
        Label sub = new Label("Track seat requests from approval to completion, preview cancellation rules, and rate drivers.");
        sub.getStyleClass().add("sub");

        VBox list = new VBox(12);
        Runnable[] reload = new Runnable[1];
        reload[0] = () -> {
            list.getChildren().clear();
            List<Booking> bookings = ServiceRegistry.get().bookings().getPassengerBookings(user.getId());
            if (bookings.isEmpty()) {
                list.getChildren().add(UiComponents.emptyState(
                    "fth-bookmark",
                    "No Bookings Yet",
                    "Search open campus rides to request your first carpool seat."));
            } else {
                for (Booking b : bookings) {
                    list.getChildren().add(bookingCard(user, b, reload[0]));
                }
                Anim.stagger(list.getChildren(), 20);
            }
        };
        reload[0].run();

        return new VBox(16, title, sub, list);
    }

    private static VBox bookingCard(User user, Booking b, Runnable reload) {
        ServiceRegistry reg = ServiceRegistry.get();
        Ride ride = b.getRide();

        Label route = new Label(ride.getOrigin() + "  →  " + ride.getDestination());
        route.getStyleClass().add("h2");

        Label details = new Label("Departure: " + UiComponents.DT_FMT.format(ride.getDepartureTime())
            + " • Pickup: " + b.getPickupPoint()
            + " • Seats: " + b.getSeatsRequested()
            + " • Driver: " + ride.getDriver().getName());
        details.getStyleClass().add("sub");
        details.setWrapText(true);

        // 5-stage visual pipeline pill row
        HBox pipeline = buildPipeline(b.getStatus());

        String feeInfo = b.getCancellationFee() > 0
            ? "  •  Cancellation Fee: PKR " + Math.round(b.getCancellationFee())
            : "";
        Label fare = new Label("Fare Share: PKR " + Math.round(b.getFareShare()) + feeInfo);
        fare.getStyleClass().add("gold-text");

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button commentsBtn = UiComponents.iconButton("Comments", "fth-message-square", "ghost-btn");
        commentsBtn.setOnAction(e -> FindRidesView.openCommentsModal(user, ride, reload));
        actions.getChildren().add(commentsBtn);

        if (BookingState.of(b).canCancel()) {
            Button cancelBtn = UiComponents.iconButton("Cancel Booking", "fth-x-circle", "danger-btn");
            cancelBtn.setOnAction(e -> openCancelPreviewModal(user, b, reload));
            actions.getChildren().add(cancelBtn);
        }

        if (b.getStatus() == BookingStatus.COMPLETED) {
            boolean alreadyRated = reg.community().hasReviewed(ride.getId(), user.getId(), ride.getDriver().getId());
            if (!alreadyRated) {
                Button rateBtn = UiComponents.iconButton("Rate Driver", "fth-star", "primary");
                rateBtn.setOnAction(e -> openRateDriverModal(user, b, reload));
                actions.getChildren().add(rateBtn);
            } else {
                actions.getChildren().add(UiComponents.pill("Driver Rated ✓", "badge-green"));
            }
        }

        if (b.getStatus() == BookingStatus.ACCEPTED || b.getStatus() == BookingStatus.COMPLETED) {
            Button receiptBtn = UiComponents.iconButton("Save Receipt (.ser)", "fth-file-text", "secondary");
            receiptBtn.setOnAction(e -> {
                TripReceipt r = reg.governance().exportReceipt(b);
                Anim.toast("Receipt Serialized", "Saved " + r.getReceiptCode() + ".ser to disk.", "BOOKING");
            });
            actions.getChildren().add(receiptBtn);
        }

        Button reportBtn = UiComponents.iconButton("Report", "fth-flag", "ghost-btn");
        reportBtn.setOnAction(e -> FindRidesView.openReportModal(user, ride));
        actions.getChildren().add(reportBtn);

        HBox top = new HBox(10, route, UiComponents.spacer(), UiComponents.bookingBadge(b.getStatus()));
        top.setAlignment(Pos.CENTER_LEFT);
        HBox bottom = new HBox(10, fare, UiComponents.spacer(), actions);
        bottom.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, top, details, pipeline, bottom);
        card.getStyleClass().add("card");
        return card;
    }

    private static HBox buildPipeline(BookingStatus current) {
        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER_LEFT);
        if (current == BookingStatus.CANCELLED || current == BookingStatus.REJECTED) {
            row.getChildren().add(UiComponents.pill("Lifecycle: " + current.getLabel(), "badge-rose"));
            return row;
        }
        BookingStatus[] stages = {
            BookingStatus.REQUESTED, BookingStatus.ACCEPTED, BookingStatus.ONGOING, BookingStatus.COMPLETED
        };
        for (int i = 0; i < stages.length; i++) {
            boolean reached = stages[i].ordinal() <= current.ordinal();
            row.getChildren().add(UiComponents.pill(
                stages[i].getLabel(),
                reached ? (stages[i] == current ? "badge-gold" : "badge-green") : "badge-purple"));
            if (i < stages.length - 1) {
                Label arrow = new Label("→");
                arrow.getStyleClass().add("muted");
                row.getChildren().add(arrow);
            }
        }
        return row;
    }

    private static void openCancelPreviewModal(User user, Booking b, Runnable reload) {
        ServiceRegistry reg = ServiceRegistry.get();
        double fee = reg.bookings().previewCancellationFee(b, LocalDateTime.now());
        String policyName = reg.governance().getPlatformSettings().getActiveCancellationPolicy().getLabel();

        Label info = new Label("Active Policy: " + policyName);
        info.getStyleClass().add("h3");
        Label feeLbl = new Label(fee > 0
            ? "Estimated Penalty Fee: PKR " + Math.round(fee)
            : "Free Cancellation: PKR 0 penalty applies.");
        feeLbl.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: "
            + (fee > 0 ? "#FCA5A5;" : "#6EE7B7;"));

        Button confirmBtn = UiComponents.iconButton("Confirm Cancellation", "fth-trash-2", "danger-btn");
        confirmBtn.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(12, info, feeLbl, confirmBtn);
        UiComponents.ModalHandle modal = UiComponents.showModal("Cancel Booking #" + b.getId(), body, 420);
        confirmBtn.setOnAction(e -> {
            reg.bookings().cancelBooking(b.getId(), user);
            modal.close();
            Anim.toast("Booking Cancelled", "Seats released atomically.", "DELETE");
            reload.run();
        });
    }

    private static void openRateDriverModal(User user, Booking b, Runnable reload) {
        final int[] stars = {5};
        HBox picker = UiComponents.starPicker(5, s -> stars[0] = s);
        TextArea commentFld = new TextArea();
        commentFld.setPromptText("Share feedback on punctuality, driving, and coordination...");
        commentFld.setPrefRowCount(3);
        commentFld.setWrapText(true);

        Button submit = UiComponents.iconButton("Submit Driver Review", "fth-check", "primary");
        submit.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(10,
            new Label("Rate Driver: " + b.getRide().getDriver().getName()) {{ getStyleClass().add("h3"); }},
            picker,
            commentFld,
            submit
        );
        UiComponents.ModalHandle modal = UiComponents.showModal("Review Driver", body, 430);
        submit.setOnAction(e -> {
            ServiceRegistry.get().community().submitReview(
                b.getRide().getId(), user, b.getRide().getDriver().getId(),
                stars[0], commentFld.getText(), false);
            modal.close();
            Anim.toast("Review Submitted", "Driver trust score updated.", "BOOKING");
            reload.run();
        });
    }
}
