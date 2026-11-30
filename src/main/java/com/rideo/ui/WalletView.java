package com.rideo.ui;

import com.rideo.persistence.jdbc.JdbcLedgerDao.ContributionLedger;
import com.rideo.model.User;
import com.rideo.serialization.TripReceipt;
import com.rideo.serialization.WeeklySummary;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Anim;
import java.util.List;
import java.util.Optional;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Travel Savings &amp; Wallet screen: live JDBC contribution ledger,
 * weekly summary export/restore via Java Object Serialization, and saved receipts.
 */
public final class WalletView {

    private WalletView() {}

    public static Node build(User user) {
        ServiceRegistry reg = ServiceRegistry.get();

        Label title = new Label("Travel Savings & Contributions");
        title.getStyleClass().add("h1");
        Label sub = new Label("Aggregated via parameterized JDBC queries. Receipts and weekly snapshots are Java-serialized to disk.");
        sub.getStyleClass().add("sub");

        // Live Ledger Cards
        ContributionLedger ledger;
        try {
            ledger = reg.governance().getContributionLedger(user.getId());
        } catch (Exception ex) {
            ledger = new ContributionLedger(0, 0, 0, 0, 0, 0);
        }

        Label[] v1 = new Label[1], v2 = new Label[1], v3 = new Label[1], v4 = new Label[1];
        HBox kpiRow = new HBox(14,
            UiComponents.statCard("Rides as Passenger", String.valueOf(ledger.ridesAsPassenger()), "fth-user", v1),
            UiComponents.statCard("Rides as Driver", String.valueOf(ledger.ridesAsDriver()), "fth-truck", v2),
            UiComponents.statCard("Total Fare Paid (PKR)", fmt(ledger.totalSpentPkr()), "fth-credit-card", v3),
            UiComponents.statCard("Est. Savings (PKR)", fmt(ledger.estimatedSavingsPkr()), "fth-trending-up", v4)
        );

        Anim.counter(v1[0], ledger.ridesAsPassenger());
        Anim.counter(v2[0], ledger.ridesAsDriver());
        Anim.counter(v3[0], (int) ledger.totalSpentPkr());
        Anim.counter(v4[0], (int) ledger.estimatedSavingsPkr());

        // Cancellation fees note
        Label feeNote = new Label(ledger.cancellationFeesPkr() > 0
            ? "⚠  Cancellation Fees Incurred: PKR " + fmt(ledger.cancellationFeesPkr())
            : "✓  No Cancellation Penalties on Your Account");
        feeNote.setStyle("-fx-text-fill: " + (ledger.cancellationFeesPkr() > 0 ? "#FCA5A5;" : "#6EE7B7;")
            + " -fx-font-size: 13px; -fx-font-weight: 700;");

        // Weekly Summary Export / Restore
        Button exportBtn = UiComponents.iconButton("Export Weekly Summary (.ser)", "fth-download", "primary");
        Button loadBtn = UiComponents.iconButton("Load Saved Summary", "fth-upload", "secondary");
        Label summaryLbl = new Label();
        summaryLbl.setWrapText(true);
        summaryLbl.getStyleClass().add("sub");

        exportBtn.setOnAction(e -> {
            WeeklySummary ws = reg.governance().exportWeeklySummary(user);
            summaryLbl.setText("✓ Exported: " + ws.getWeekStart() + " to " + ws.getWeekEnd()
                + " | Rides: " + ws.getRidesTaken() + " taken, " + ws.getRidesOffered() + " offered"
                + " | Spent: PKR " + fmt(ws.getTotalSpentPkr())
                + " | Est. Savings: PKR " + fmt(ws.getEstimatedSavingsPkr()));
            Anim.toast("Summary Serialized", "Saved to ~/.rideo/data/summaries/ as .ser", "BOOKING");
        });

        loadBtn.setOnAction(e -> {
            Optional<WeeklySummary> loaded = reg.governance().loadSavedWeeklySummary(user.getId());
            if (loaded.isPresent()) {
                WeeklySummary ws = loaded.get();
                summaryLbl.setText("✓ Loaded from disk: " + ws.getWeekStart() + " — " + ws.getWeekEnd()
                    + " | Spent: PKR " + fmt(ws.getTotalSpentPkr())
                    + " | Collected: PKR " + fmt(ws.getTotalEarnedPkr())
                    + " | Savings: PKR " + fmt(ws.getEstimatedSavingsPkr())
                    + " | Penalties: PKR " + fmt(ws.getCancellationFeesPkr())
                    + " | Generated: " + ws.getGeneratedAt().toLocalDate());
                Anim.toast("Summary Loaded", "Deserialized from ~/.rideo/data/summaries/", "BOOKING");
            } else {
                summaryLbl.setText("No saved weekly summary found. Click Export first.");
                Anim.shake(loadBtn);
            }
        });

        VBox summaryPanel = new VBox(10,
            new Label("Weekly Summary Export") {{ getStyleClass().add("h2"); }},
            new Label("Java Object Serialization — saves snapshot to ~/.rideo/data/summaries/*.ser") {{
                getStyleClass().add("muted");
            }},
            new HBox(10, exportBtn, loadBtn),
            summaryLbl
        );
        summaryPanel.getStyleClass().add("panel");

        // Receipts
        VBox receiptsPanel = buildReceiptsPanel(user);

        return new VBox(16, title, sub, kpiRow, feeNote, summaryPanel, receiptsPanel);
    }

    private static VBox buildReceiptsPanel(User user) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(8);

        Runnable reload = () -> {
            list.getChildren().clear();
            List<TripReceipt> receipts = reg.governance().loadSavedReceipts();
            List<TripReceipt> mine = receipts.stream()
                .filter(r -> r.getPassengerName().equalsIgnoreCase(user.getName())
                    || r.getDriverName().equalsIgnoreCase(user.getName()))
                .toList();
            if (mine.isEmpty()) {
                list.getChildren().add(new Label("No serialized receipts yet. Complete a ride to auto-generate.") {{
                    getStyleClass().add("sub");
                }});
            } else {
                for (TripReceipt r : mine) {
                    list.getChildren().add(receiptCard(r));
                }
                Anim.stagger(list.getChildren(), 15);
            }
        };
        reload.run();

        Button refreshButton = UiComponents.iconButton("Refresh", "fth-refresh-cw", "ghost-btn");
        refreshButton.setOnAction(e -> reload.run());

        return new VBox(12,
            new HBox(10,
                new Label("Your Trip Receipts") {{ getStyleClass().add("h2"); }},
                UiComponents.spacer(),
                refreshButton
            ),
            new Label("Auto-generated .ser files at ride completion — deserialized from ~/.rideo/data/receipts/") {{
                getStyleClass().add("muted");
            }},
            list
        );
    }

    private static HBox receiptCard(TripReceipt r) {
        Label code = new Label(r.getReceiptCode());
        code.getStyleClass().add("gold-text");
        Label route = new Label(r.getRoute());
        route.getStyleClass().add("h3");
        Label meta = new Label("Dep: " + UiComponents.DT_FMT.format(r.getDepartureTime())
            + " • Seats: " + r.getSeats()
            + " • Strategy: " + r.getStrategyUsed()
            + " • Status: " + r.getStatus());
        meta.getStyleClass().add("muted");
        Label fare = new Label("PKR " + fmt(r.getFarePaidPkr())
            + (r.getCancellationFeePkr() > 0 ? " + PKR " + fmt(r.getCancellationFeePkr()) + " (fee)" : ""));
        fare.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: #6EE7B7;");
        VBox left = new VBox(3, code, route, meta);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox row = new HBox(14, left, fare);
        row.getStyleClass().add("card");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static String fmt(double v) {
        return String.valueOf(Math.round(v));
    }
}
