package com.rideo.ui;

import com.rideo.model.*;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Anim;
import java.time.LocalDateTime;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/**
 * Driver hub: publish rides, manage bookings (State + JDBC approve/reject),
 * manage vehicles, review passengers, and track active routes.
 */
public final class DriverView {

    private DriverView() {}

    public static Node build(User user) {
        Label title = new Label("Driver Command Centre");
        title.getStyleClass().add("h1");
        Label sub = new Label("Publish rides, review seat requests, approve via JDBC transactions, and rate your passengers.");
        sub.getStyleClass().add("sub");

        ToggleButton tabPublish = new ToggleButton("Publish Ride");
        ToggleButton tabRequests = new ToggleButton("Seat Requests");
        ToggleButton tabMyRides = new ToggleButton("My Rides");
        ToggleButton tabVehicles = new ToggleButton("Vehicles");
        ToggleGroup tg = new ToggleGroup();
        tabPublish.setToggleGroup(tg); tabRequests.setToggleGroup(tg);
        tabMyRides.setToggleGroup(tg); tabVehicles.setToggleGroup(tg);
        for (ToggleButton t : List.of(tabPublish, tabRequests, tabMyRides, tabVehicles)) {
            t.getStyleClass().add("subtab");
            t.setPrefWidth(185);
        }
        tabPublish.setSelected(true);

        HBox tabBar = new HBox(8, tabPublish, tabRequests, tabMyRides, tabVehicles);
        tabBar.setAlignment(Pos.CENTER_LEFT);

        StackPane body = new StackPane();
        tg.selectedToggleProperty().addListener((o, was, now) -> {
            if (now == null) { was.setSelected(true); return; }
            body.getChildren().clear();
            if (now == tabPublish) body.getChildren().add(buildPublishPanel(user));
            else if (now == tabRequests) body.getChildren().add(buildRequestsPanel(user));
            else if (now == tabMyRides) body.getChildren().add(buildMyRidesPanel(user, tabRequests));
            else body.getChildren().add(buildVehiclesPanel(user));
        });
        body.getChildren().add(buildPublishPanel(user));

        return new VBox(16, title, sub, tabBar, body);
    }

    // ── Publish Ride Panel ──────────────────────────────────────────────────
    private static VBox buildPublishPanel(User user) {
        ServiceRegistry reg = ServiceRegistry.get();
        List<Vehicle> vehicles = reg.vehicles().getVehiclesForDriver(user.getId());

        if (vehicles.isEmpty()) {
            VBox empty = UiComponents.emptyState("fth-truck",
                "No Vehicles Registered",
                "Register at least one vehicle in the Vehicles tab before publishing a ride.");
            return new VBox(14, new Label("Publish a New Ride") {{ getStyleClass().add("h2"); }}, empty);
        }

        ComboBox<Vehicle> vehBox = new ComboBox<>();
        vehBox.getItems().addAll(vehicles);
        vehBox.setValue(vehicles.get(0));
        vehBox.setMaxWidth(Double.MAX_VALUE);

        List<CampusLocation> locations = reg.governance().getActiveLocations();
        List<String> locNames = locations.stream().map(CampusLocation::getName).toList();

        ComboBox<String> originBox = new ComboBox<>();
        originBox.getItems().addAll(locNames);
        originBox.setEditable(true);
        originBox.setMaxWidth(Double.MAX_VALUE);
        if (!locNames.isEmpty()) originBox.setValue(locNames.get(1));

        ComboBox<String> destBox = new ComboBox<>();
        destBox.getItems().addAll(locNames);
        destBox.setEditable(true);
        destBox.setMaxWidth(Double.MAX_VALUE);
        if (!locNames.isEmpty()) destBox.setValue(locNames.get(0));

        DatePicker datePicker = new DatePicker(java.time.LocalDate.now().plusDays(1));
        datePicker.setMaxWidth(Double.MAX_VALUE);
        ComboBox<Integer> hourBox = new ComboBox<>();
        ComboBox<Integer> minBox = new ComboBox<>();
        for (int h = 6; h <= 22; h++) hourBox.getItems().add(h);
        hourBox.getItems().addAll(0, 15, 30, 45);
        minBox.getItems().addAll(0, 15, 30, 45);
        hourBox.setValue(8); minBox.setValue(0);

        Spinner<Integer> seatsSpinner = new Spinner<>(1,
            vehBox.getValue() != null ? vehBox.getValue().getSeatCapacity() : 4, 2);
        seatsSpinner.setEditable(true);
        seatsSpinner.setMaxWidth(Double.MAX_VALUE);
        vehBox.setOnAction(e -> {
            if (vehBox.getValue() != null) {
                seatsSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                    1, vehBox.getValue().getSeatCapacity(), Math.min(seatsSpinner.getValue(), vehBox.getValue().getSeatCapacity())));
            }
        });

        TextField costFld = new TextField("900");
        costFld.getStyleClass().add("field");
        costFld.setMaxWidth(Double.MAX_VALUE);

        TextField distFld = new TextField("12");
        distFld.getStyleClass().add("field");
        distFld.setMaxWidth(Double.MAX_VALUE);

        ComboBox<CostStrategyType> stratBox = new ComboBox<>();
        stratBox.getItems().addAll(CostStrategyType.values());
        stratBox.setValue(reg.governance().getPlatformSettings().getDefaultCostStrategy());
        stratBox.setMaxWidth(Double.MAX_VALUE);

        TextArea notesFld = new TextArea();
        notesFld.setPromptText("Pickup gate details, AC availability, luggage space...");
        notesFld.setPrefRowCount(2);
        notesFld.setWrapText(true);

        Label errLbl = new Label();
        errLbl.getStyleClass().add("error");
        errLbl.setVisible(false); errLbl.setManaged(false);

        Button publish = UiComponents.iconButton("Publish Ride", "fth-send", "primary");
        publish.setMaxWidth(Double.MAX_VALUE);
        publish.setOnAction(e -> {
            errLbl.setVisible(false); errLbl.setManaged(false);
            try {
                LocalDateTime dep = LocalDateTime.of(
                    datePicker.getValue(), java.time.LocalTime.of(
                        hourBox.getValue() != null ? hourBox.getValue() : 8,
                        minBox.getValue() != null ? minBox.getValue() : 0));
                double cost = Double.parseDouble(costFld.getText().trim());
                double dist = Double.parseDouble(distFld.getText().trim());
                Ride ride = reg.rides().publishRide(user, vehBox.getValue().getId(),
                    originBox.getValue(), destBox.getValue(),
                    dep, seatsSpinner.getValue(), cost, dist, stratBox.getValue(), notesFld.getText());
                Anim.toast("Ride Published!", ride.getOrigin() + " → " + ride.getDestination() + " is now live.", "BOOKING");
            } catch (Exception ex) {
                errLbl.setText(ex.getMessage());
                errLbl.setVisible(true); errLbl.setManaged(true);
                Anim.shake(errLbl);
            }
        });

        VBox panel = new VBox(10,
            new Label("Publish a New Ride") {{ getStyleClass().add("h2"); }},
            new Label("Vehicle") {{ getStyleClass().add("muted"); }}, vehBox,
            new Label("Origin & Destination") {{ getStyleClass().add("muted"); }},
            new HBox(10, originBox, destBox),
            new Label("Departure") {{ getStyleClass().add("muted"); }},
            new HBox(10, datePicker, hourBox, minBox),
            new Label("Seats Offered") {{ getStyleClass().add("muted"); }}, seatsSpinner,
            new HBox(16,
                new VBox(4, new Label("Total Cost (PKR)") {{ getStyleClass().add("muted"); }}, costFld),
                new VBox(4, new Label("Distance (km)") {{ getStyleClass().add("muted"); }}, distFld),
                new VBox(4, new Label("Cost Strategy") {{ getStyleClass().add("muted"); }}, stratBox)
            ),
            new Label("Ride Notes") {{ getStyleClass().add("muted"); }}, notesFld,
            errLbl, publish
        );
        panel.getStyleClass().add("panel");
        return new VBox(14, panel);
    }

    // ── Seat Requests Panel ─────────────────────────────────────────────────
    private static VBox buildRequestsPanel(User user) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(10);

        Runnable reload = () -> {
            list.getChildren().clear();
            var pending = reg.bookings().getPendingDriverRequests(user.getId());
            if (pending.isEmpty()) {
                list.getChildren().add(UiComponents.emptyState(
                    "fth-clock", "No Pending Requests",
                    "You will see incoming seat requests here once riders book your rides."));
            } else {
                for (Booking b : pending) {
                    list.getChildren().add(buildRequestCard(user, b, list));
                }
                Anim.stagger(list.getChildren(), 20);
            }
        };
        reload.run();

        return new VBox(12,
            new Label("Incoming Seat Requests") {{ getStyleClass().add("h2"); }},
            new Label("Approve via atomic JDBC transaction — seats decrement and cost shares recalculate instantly.") {{
                getStyleClass().add("sub"); setWrapText(true);
            }},
            list
        );
    }

    private static HBox buildRequestCard(User driver, Booking b, VBox list) {
        ServiceRegistry reg = ServiceRegistry.get();
        Ride ride = b.getRide();
        User passenger = b.getPassenger();

        Label pasLbl = new Label(passenger.getName() + " (" + passenger.getRole().getLabel() + ")");
        pasLbl.getStyleClass().add("h3");
        Label ratingLbl = new Label("★ " + passenger.getRatingAverage() + "  (" + passenger.getRatingCount() + " reviews)");
        ratingLbl.getStyleClass().add("gold-text");
        Label rideLbl = new Label(ride.getOrigin() + " → " + ride.getDestination()
            + " • " + UiComponents.DT_FMT.format(ride.getDepartureTime()));
        rideLbl.getStyleClass().add("sub");
        Label seatLbl = new Label("Seats: " + b.getSeatsRequested()
            + " • Pickup: " + b.getPickupPoint()
            + " • Est. Fare: PKR " + Math.round(b.getFareShare()));
        seatLbl.getStyleClass().add("muted");

        VBox info = new VBox(4, pasLbl, ratingLbl, rideLbl, seatLbl);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button approve = UiComponents.iconButton("Approve", "fth-check", "primary");
        Button reject = UiComponents.iconButton("Reject", "fth-x", "danger-btn");

        approve.setOnAction(e -> {
            try {
                reg.bookings().approveBooking(b.getId(), driver);
                Anim.toast("Booking Approved", passenger.getName() + "'s seat(s) confirmed via JDBC.", "BOOKING");
                list.getChildren().remove(approve.getParent());
            } catch (Exception ex) {
                Anim.toast("Approval Failed", ex.getMessage(), "ERROR");
            }
        });
        reject.setOnAction(e -> {
            reg.bookings().rejectBooking(b.getId(), driver);
            Anim.toast("Request Declined", passenger.getName() + " has been notified.", "DELETE");
            list.getChildren().remove(reject.getParent());
        });

        HBox card = new HBox(12, info, approve, reject);
        card.getStyleClass().add("card");
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    // ── My Rides Panel ──────────────────────────────────────────────────────
    private static VBox buildMyRidesPanel(User user, ToggleButton requestsTab) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(10);

        Runnable reload = () -> {
            list.getChildren().clear();
            var rides = reg.rides().getRidesByDriver(user.getId());
            if (rides.isEmpty()) {
                list.getChildren().add(UiComponents.emptyState("fth-map", "No Rides Published",
                    "Head to Publish Ride to offer your first campus carpool."));
            } else {
                for (Ride r : rides) {
                    list.getChildren().add(buildMyRideCard(user, r, list, requestsTab));
                }
                Anim.stagger(list.getChildren(), 20);
            }
        };
        reload.run();

        return new VBox(12,
            new Label("Your Published Rides") {{ getStyleClass().add("h2"); }},
            new Label("Manage lifecycle, view passengers, and rate riders after trip completion.") {{
                getStyleClass().add("sub");
            }},
            list
        );
    }

    private static VBox buildMyRideCard(User driver, Ride ride, VBox list, ToggleButton reqTab) {
        ServiceRegistry reg = ServiceRegistry.get();
        Label route = new Label(ride.getOrigin() + " → " + ride.getDestination());
        route.getStyleClass().add("h2");
        Label meta = new Label(UiComponents.DT_FMT.format(ride.getDepartureTime())
            + " • " + ride.getAvailableSeats() + "/" + ride.getTotalSeats() + " seats free"
            + " • PKR " + Math.round(ride.getTotalCost()) + " total");
        meta.getStyleClass().add("sub");
        Label strat = new Label("Strategy: " + ride.getCostStrategy().getLabel());
        strat.getStyleClass().add("muted");

        HBox top = new HBox(10, route, UiComponents.spacer(), UiComponents.rideBadge(ride.getStatus()));
        top.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);

        switch (ride.getStatus()) {
            case REQUESTED, ACCEPTED -> {
                Button start = UiComponents.iconButton("Start Ride", "fth-play", "primary");
                start.setOnAction(e -> {
                    reg.rides().startRide(ride.getId(), driver.getId());
                    Anim.toast("Ride Started!", "Your route is now ONGOING.", "BOOKING");
                    list.getChildren().clear();
                    list.getChildren().add(buildMyRidesPanel(driver, reqTab));
                });
                Button cancel = UiComponents.iconButton("Cancel", "fth-x-circle", "danger-btn");
                cancel.setOnAction(e -> Anim.trashDelete(cancel.getParent().getParent() instanceof VBox vb ? vb : new VBox(), () -> {
                    reg.rides().cancelRide(ride.getId(), driver.getId());
                    Anim.toast("Ride Cancelled", "All riders notified with zero penalty.", "DELETE");
                    list.getChildren().clear();
                    list.getChildren().add(buildMyRidesPanel(driver, reqTab));
                }));
                actions.getChildren().addAll(start, cancel);
            }
            case ONGOING -> {
                Button complete = UiComponents.iconButton("Mark Complete", "fth-check-circle", "primary");
                complete.setOnAction(e -> {
                    reg.rides().completeRide(ride.getId(), driver.getId());
                    Anim.toast("Ride Completed!", "Receipts saved. Rate your passengers!", "BOOKING");
                    list.getChildren().clear();
                    list.getChildren().add(buildMyRidesPanel(driver, reqTab));
                });
                actions.getChildren().add(complete);
            }
            case COMPLETED -> {
                // Show passenger rating buttons
                List<Booking> bookings = reg.bookings().getBookingsForRide(ride.getId());
                for (Booking b : bookings) {
                    if (b.getStatus() == BookingStatus.COMPLETED
                        && !reg.community().hasReviewed(ride.getId(), driver.getId(), b.getPassenger().getId())) {
                        Button ratePass = UiComponents.iconButton("Rate " + b.getPassenger().getName().split(" ")[0], "fth-star", "secondary");
                        ratePass.setOnAction(e -> openRatePassengerModal(driver, ride, b));
                        actions.getChildren().add(ratePass);
                    }
                }
            }
            default -> {}
        }

        Button commentsBtn = UiComponents.iconButton("Discussion", "fth-message-square", "ghost-btn");
        commentsBtn.setOnAction(e -> FindRidesView.openCommentsModal(driver, ride, () -> {}));
        actions.getChildren().add(commentsBtn);

        HBox bottom = new HBox(strat, UiComponents.spacer(), actions);
        bottom.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(8, top, meta, bottom);
        card.getStyleClass().add("card");
        return card;
    }

    private static void openRatePassengerModal(User driver, Ride ride, Booking b) {
        final int[] stars = {5};
        HBox picker = UiComponents.starPicker(5, s -> stars[0] = s);
        TextArea txt = new TextArea();
        txt.setPromptText("Rate this passenger's punctuality and conduct...");
        txt.setPrefRowCount(3);
        txt.setWrapText(true);

        Button submit = UiComponents.iconButton("Submit Review", "fth-check", "primary");
        submit.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(10,
            new Label("Rate " + b.getPassenger().getName()) {{ getStyleClass().add("h3"); }},
            picker, txt, submit
        );
        UiComponents.ModalHandle modal = UiComponents.showModal("Review Passenger", body, 420);
        submit.setOnAction(e -> {
            ServiceRegistry.get().community().submitReview(
                ride.getId(), driver, b.getPassenger().getId(), stars[0], txt.getText(), true);
            modal.close();
            Anim.toast("Review Submitted", b.getPassenger().getName() + " rated " + stars[0] + "★.", "BOOKING");
        });
    }

    // ── Vehicles Panel ──────────────────────────────────────────────────────
    private static VBox buildVehiclesPanel(User user) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(10);

        Runnable[] reloadArr = new Runnable[1];
        reloadArr[0] = () -> {
            list.getChildren().clear();
            List<Vehicle> vehicles = reg.vehicles().getVehiclesForDriver(user.getId());
            if (vehicles.isEmpty()) {
                list.getChildren().add(UiComponents.emptyState("fth-truck",
                    "No Vehicles Yet", "Register your first campus commute vehicle below."));
            } else {
                for (Vehicle v : vehicles) {
                    list.getChildren().add(vehicleCard(user, v, reloadArr));
                }
                Anim.stagger(list.getChildren(), 20);
            }
        };
        reloadArr[0].run();

        Button addBtn = UiComponents.iconButton("Register New Vehicle", "fth-plus-circle", "primary");
        addBtn.setOnAction(e -> openAddVehicleModal(user, reloadArr[0]));

        return new VBox(12,
            new HBox(10,
                new Label("My Registered Vehicles") {{ getStyleClass().add("h2"); }},
                UiComponents.spacer(), addBtn),
            list
        );
    }

    private static HBox vehicleCard(User user, Vehicle v, Runnable[] reloadArr) {
        ServiceRegistry reg = ServiceRegistry.get();
        Label nameLbl = new Label(v.getMake() + " " + v.getModel() + " (" + v.getColor() + ")");
        nameLbl.getStyleClass().add("h3");
        Label plate = new Label(v.getPlateNumber() + " • " + v.getSeatCapacity() + " seats"
            + (v.isAirConditioned() ? " • AC" : ""));
        plate.getStyleClass().add("muted");
        VBox info = new VBox(3, nameLbl, plate);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button del = UiComponents.iconButton("Remove", "fth-trash-2", "danger-btn");
        del.setOnAction(e -> Anim.trashDelete(del.getParent() instanceof HBox hb ? hb : new HBox(), () -> {
            reg.vehicles().removeVehicle(v.getId(), user.getId());
            Anim.toast("Vehicle Removed", v.getPlateNumber() + " deleted from your garage.", "DELETE");
            reloadArr[0].run();
        }));

        HBox card = new HBox(12, info, del);
        card.getStyleClass().add("card");
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    private static void openAddVehicleModal(User user, Runnable reload) {
        TextField make = field("Manufacturer (e.g. Honda)");
        TextField model = field("Model (e.g. Civic 1.5T)");
        TextField plate = field("License Plate (e.g. LEA-4821)");
        TextField color = field("Color (e.g. Pearl White)");
        Spinner<Integer> seats = new Spinner<>(1, 7, 3);
        seats.setMaxWidth(Double.MAX_VALUE);
        CheckBox ac = new CheckBox("Air Conditioned");
        ac.setSelected(true);
        ac.getStyleClass().add("check-box");

        Button submit = UiComponents.iconButton("Save Vehicle", "fth-save", "primary");
        submit.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(10,
            new Label("Make") {{ getStyleClass().add("muted"); }}, make,
            new Label("Model") {{ getStyleClass().add("muted"); }}, model,
            new HBox(10,
                new VBox(4, new Label("Plate") {{ getStyleClass().add("muted"); }}, plate),
                new VBox(4, new Label("Color") {{ getStyleClass().add("muted"); }}, color)),
            new Label("Passenger Seats") {{ getStyleClass().add("muted"); }}, seats,
            ac, submit
        );
        UiComponents.ModalHandle modal = UiComponents.showModal("Register Vehicle", body, 420);
        submit.setOnAction(e -> {
            try {
                ServiceRegistry.get().vehicles().addVehicle(user,
                    make.getText(), model.getText(), plate.getText(),
                    color.getText(), seats.getValue(), ac.isSelected());
                modal.close();
                Anim.toast("Vehicle Registered", plate.getText() + " added to your garage.", "BOOKING");
                reload.run();
            } catch (Exception ex) {
                Anim.toast("Error", ex.getMessage(), "ERROR");
                Anim.shake(body);
            }
        });
    }

    private static TextField field(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.getStyleClass().add("field");
        tf.setMaxWidth(Double.MAX_VALUE);
        return tf;
    }
}
