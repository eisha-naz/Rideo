package com.rideo.ui;

import com.rideo.model.NotificationRecord;
import com.rideo.model.Review;
import com.rideo.model.User;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Anim;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Reviews, Ratings &amp; Notifications screen:
 * mutual trust scores, comment feed, inbox management with dustbin delete.
 */
public final class ReviewsAndNotifView {

    private ReviewsAndNotifView() {}

    public static Node build(User user) {
        Label title = new Label("Reviews, Ratings & Notifications");
        title.getStyleClass().add("h1");
        Label sub = new Label("Your trust record on Rideo — reviews received, unread notifications, and Observer-driven alerts.");
        sub.getStyleClass().add("sub");

        // Trust Profile
        VBox trustPanel = buildTrustPanel(user);

        // Notifications
        VBox notifPanel = buildNotifPanel(user);

        return new VBox(16, title, sub, trustPanel, notifPanel);
    }

    private static VBox buildTrustPanel(User user) {
        ServiceRegistry reg = ServiceRegistry.get();
        List<Review> reviews = reg.community().getReviewsForUser(user.getId());

        Label trustTitle = new Label("Trust Score & Reviews Received");
        trustTitle.getStyleClass().add("h2");

        // Star display
        HBox stars = new HBox(5);
        stars.setAlignment(Pos.CENTER_LEFT);
        int fullStars = (int) Math.floor(user.getRatingAverage());
        for (int i = 1; i <= 5; i++) {
            FontIcon fi = new FontIcon("fth-star");
            fi.setIconSize(22);
            fi.setIconColor(i <= fullStars ? Color.web("#FCD34D") : Color.web("#25324A"));
            stars.getChildren().add(fi);
        }
        Label scoreNum = new Label(String.format("  %.2f / 5.00  (%d reviews)", user.getRatingAverage(), user.getRatingCount()));
        scoreNum.getStyleClass().add("gold-text");
        HBox scoreRow = new HBox(10, stars, scoreNum);
        scoreRow.setAlignment(Pos.CENTER_LEFT);

        VBox reviewList = new VBox(8);
        if (reviews.isEmpty()) {
            reviewList.getChildren().add(new Label("No reviews yet — complete rides to build your trust score.") {{
                getStyleClass().add("sub");
            }});
        } else {
            for (Review r : reviews) {
                reviewList.getChildren().add(reviewCard(r));
            }
            Anim.stagger(reviewList.getChildren(), 20);
        }

        VBox panel = new VBox(10, trustTitle, scoreRow, reviewList);
        panel.getStyleClass().add("panel");
        return panel;
    }

    private static HBox reviewCard(Review r) {
        // Build gold star row
        HBox stars = new HBox(3);
        for (int i = 1; i <= 5; i++) {
            FontIcon fi = new FontIcon("fth-star");
            fi.setIconSize(14);
            fi.setIconColor(i <= r.getRating() ? Color.web("#FCD34D") : Color.web("#25324A"));
            stars.getChildren().add(fi);
        }

        Label who = new Label(r.getReviewer().getName()
            + (r.isDriverReviewingPassenger() ? " (Driver)" : " (Passenger)"));
        who.getStyleClass().add("gold-text");
        Label when = new Label(UiComponents.DT_FMT.format(r.getCreatedAt()));
        when.getStyleClass().add("muted");
        Label comment = new Label(r.getComment().isBlank() ? "No comment left." : r.getComment());
        comment.setWrapText(true);
        comment.setStyle("-fx-text-fill: #EAF2FF; -fx-font-size: 13px;");

        HBox head = new HBox(8, who, stars, UiComponents.spacer(), when);
        head.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(5, head, comment);
        card.getStyleClass().add("card");
        HBox.setHgrow(card, Priority.ALWAYS);
        HBox row = new HBox(card);
        return row;
    }

    private static VBox buildNotifPanel(User user) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox list = new VBox(8);

        Runnable[] reloadArr = new Runnable[1];
        reloadArr[0] = () -> {
            list.getChildren().clear();
            List<NotificationRecord> notifs = reg.community().getNotifications(user.getId());
            if (notifs.isEmpty()) {
                list.getChildren().add(new Label("Your notification inbox is empty.") {{
                    getStyleClass().add("sub");
                }});
            } else {
                for (NotificationRecord n : notifs) {
                    list.getChildren().add(notifCard(user, n, reloadArr, list));
                }
                Anim.stagger(list.getChildren(), 15);
            }
        };
        reloadArr[0].run();

        Button markAllBtn = UiComponents.iconButton("Mark All Read", "fth-check-square", "secondary");
        markAllBtn.setOnAction(e -> {
            reg.community().markAllNotificationsRead(user.getId());
            reloadArr[0].run();
            Anim.toast("Inbox Cleared", "All notifications marked as read.", "BOOKING");
        });

        return new VBox(12,
            new HBox(10,
                new Label("Notification Inbox") {{ getStyleClass().add("h2"); }},
                UiComponents.spacer(), markAllBtn),
            new Label("Observer-driven alerts persisted to SQLite — booking updates, ride changes, and dispute notifications.") {{
                getStyleClass().add("muted"); setWrapText(true);
            }},
            list
        );
    }

    private static HBox notifCard(User user, NotificationRecord n, Runnable[] reloadArr, VBox list) {
        String catCss = switch (n.getCategory()) {
            case "BOOKING" -> "badge-gold";
            case "RIDE" -> "badge-purple";
            case "COMMENT" -> "badge-purple";
            case "DISPUTE" -> "badge-rose";
            default -> "badge-green";
        };
        Label titleLbl = new Label(n.getTitle());
        titleLbl.setStyle("-fx-font-weight: " + (n.isReadFlag() ? "normal" : "700")
            + "; -fx-text-fill: " + (n.isReadFlag() ? "#9FB4D6;" : "#F2F7FF;"));
        Label msgLbl = new Label(n.getMessage());
        msgLbl.setWrapText(true);
        msgLbl.getStyleClass().add("muted");
        Label when = new Label(UiComponents.DT_FMT.format(n.getCreatedAt()));
        when.getStyleClass().add("muted");
        VBox info = new VBox(3, new HBox(8, titleLbl, UiComponents.spacer(), when), msgLbl);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button del = UiComponents.iconButton("", "fth-trash-2", "danger-btn");
        HBox row = new HBox(10, UiComponents.pill(n.getCategory(), catCss), info, del);
        row.getStyleClass().add("card");
        row.setAlignment(Pos.CENTER_LEFT);

        del.setOnAction(e -> Anim.trashDelete(row, () -> {
            ServiceRegistry.get().community().deleteNotification(n.getId());
            list.getChildren().remove(row);
            Anim.toast("Notification Deleted", n.getTitle() + " removed from inbox.", "DELETE");
        }));
        return row;
    }
}
