package com.skillbridge.model;

import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.interfaces.Rateable;
import com.skillbridge.util.Validator;

/** A rating (1-5) and comment one participant leaves for the other after a completed exchange. */
public class Feedback extends BaseEntity {

    private long exchangeId;
    private long reviewerId;
    private long revieweeId;
    private int rating;
    private String comment;

    private Feedback() {
        super();
    }

    public Feedback(long exchangeId, long reviewerId, long revieweeId, int rating, String comment)
            throws ValidationException {
        super();
        this.exchangeId = exchangeId;
        this.reviewerId = reviewerId;
        this.revieweeId = revieweeId;
        this.rating = Validator.requireRange(rating, Rateable.MIN_RATING, Rateable.MAX_RATING, "Rating");
        this.comment = Validator.optionalText(comment, "Feedback", 500);
    }

    public long getExchangeId() {
        return exchangeId;
    }

    public long getReviewerId() {
        return reviewerId;
    }

    public long getRevieweeId() {
        return revieweeId;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }
}
