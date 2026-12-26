package com.eduar2tc.calculator.ui.widgets;

import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.NestedScrollingParent3;
import androidx.core.view.NestedScrollingParentHelper;
import androidx.core.view.ViewCompat;
import androidx.customview.widget.ViewDragHelper;

import com.eduar2tc.calculator.R;

/**
 * Self-contained vertical top-sheet container backed by {@link ViewDragHelper} and
 * {@link NestedScrollingParent3}.
 *
 * <p>Guarantees by construction:
 * <ul>
 *   <li>Multi-touch safe ({@code ViewDragHelper} manages {@code activePointerId}).</li>
 *   <li>Hard maximum sheet height ({@value #MAX_SHEET_HEIGHT_RATIO} of container height) so the
 *       calculator UI is never completely pushed off-screen.</li>
 *   <li>Single source of truth ({@code mCurrentOffset}) keeping
 *       {@code sheet.bottom == content.top == mCurrentOffset} at all times.</li>
 *   <li>Frozen drag range while actively dragging so async Room updates cannot cause jumps.</li>
 *   <li>State preserved across configuration changes via {@link SavedState}.</li>
 * </ul>
 */
public class TopSheetContainer extends ViewGroup implements NestedScrollingParent3 {

    public static final float MAX_SHEET_HEIGHT_RATIO = 0.50f;
    private static final float FLING_VELOCITY_THRESHOLD = 750f; // px/s
    private static final float SNAP_FRACTION = 0.30f;

    public interface OnStateChangeListener {
        void onStateChanged(boolean isOpen);
    }

    private final ViewDragHelper mDragHelper;
    private final NestedScrollingParentHelper mNestedScrollingHelper;
    private final int mTouchSlop;

    private View mSheetView;
    private View mContentView;
    private View mDragHandleZone;
    private View mScrollingChild;

    private int mSheetHeight = 0;
    private int mActiveMaxOffset = 0;
    private int mCurrentOffset = 0;
    private boolean mIsOpen = false;
    private boolean mIsNestedScrolling = false;
    private boolean mNestedDragStartedFromOpen = true;

    private float mDownX = 0f;
    private float mDownY = 0f;
    private boolean mTouchInDragZone = false;
    private boolean mTouchInSheet = false;
    private boolean mTouchInScrollingList = false;
    private boolean mHorizontalScrollLocked = false;
    private int mDownPointerId = MotionEvent.INVALID_POINTER_ID;

    private OnStateChangeListener mListener;

    public TopSheetContainer(@NonNull Context context) {
        this(context, null);
    }

    public TopSheetContainer(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TopSheetContainer(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mNestedScrollingHelper = new NestedScrollingParentHelper(this);
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        mDragHelper = ViewDragHelper.create(this, 1.0f, new DragCallback());
        mDragHelper.setMinVelocity(FLING_VELOCITY_THRESHOLD);
        setClipChildren(true);
        setClipToPadding(true);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        if (getChildCount() != 2) {
            throw new IllegalStateException("TopSheetContainer requires exactly 2 children: [sheet, content]");
        }
        mSheetView = getChildAt(0);
        mContentView = getChildAt(1);
        mDragHandleZone = mContentView.findViewById(R.id.textViewContainer);
        mScrollingChild = mSheetView.findViewById(R.id.recyclerViewHistory);
        mSheetView.setVisibility(View.INVISIBLE);
    }

    public void setOnStateChangeListener(@Nullable OnStateChangeListener listener) {
        mListener = listener;
    }

    public boolean isOpen() {
        return mIsOpen;
    }

    public void open() {
        if (mIsOpen && mCurrentOffset == mSheetHeight) return;
        setOpenInternal(true, true);
    }

    public void close() {
        if (!mIsOpen && mCurrentOffset == 0) return;
        setOpenInternal(false, true);
    }

    public void toggle() {
        if (mIsOpen) close();
        else open();
    }

    private void setOpenInternal(boolean open, boolean animate) {
        mIsOpen = open;
        int targetOffset = open ? mSheetHeight : 0;

        if (mSheetView == null || mContentView == null || mSheetHeight == 0) {
            notifyListener();
            return;
        }

        if (animate) {
            mActiveMaxOffset = mSheetHeight;
            mSheetView.setVisibility(View.VISIBLE);
            if (mDragHelper.smoothSlideViewTo(mContentView, 0, targetOffset)) {
                ViewCompat.postInvalidateOnAnimation(this);
            } else {
                applyOffset(targetOffset);
                mSheetView.setVisibility(open ? View.VISIBLE : View.INVISIBLE);
            }
        } else {
            mDragHelper.abort();
            applyOffset(targetOffset);
            mSheetView.setVisibility(open ? View.VISIBLE : View.INVISIBLE);
        }
        notifyListener();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);

        int innerWidth = Math.max(0, widthSize - getPaddingLeft() - getPaddingRight());
        int innerHeight = Math.max(0, heightSize - getPaddingTop() - getPaddingBottom());

        int maxSheetHeight = (int) (innerHeight * MAX_SHEET_HEIGHT_RATIO);

        mContentView.measure(
                MeasureSpec.makeMeasureSpec(innerWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(innerHeight, MeasureSpec.EXACTLY)
        );
        mSheetView.measure(
                MeasureSpec.makeMeasureSpec(innerWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(maxSheetHeight, MeasureSpec.AT_MOST)
        );

        setMeasuredDimension(widthSize, heightSize);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int newSheetHeight = mSheetView.getMeasuredHeight();
        boolean isActivelyDraggingOrSettling =
                mDragHelper.getViewDragState() != ViewDragHelper.STATE_IDLE || mIsNestedScrolling;

        mSheetHeight = newSheetHeight;

        if (!isActivelyDraggingOrSettling) {
            mActiveMaxOffset = mSheetHeight;
            mCurrentOffset = mIsOpen ? mSheetHeight : 0;
            mSheetView.setVisibility(mIsOpen && mSheetHeight > 0 ? View.VISIBLE : View.INVISIBLE);
        } else {
            mCurrentOffset = clampOffset(mCurrentOffset, mActiveMaxOffset);
        }

        int padLeft = getPaddingLeft();
        int padTop = getPaddingTop();
        int right = padLeft + mContentView.getMeasuredWidth();

        int sheetTop = padTop + mCurrentOffset - mSheetHeight;
        int sheetBottom = padTop + mCurrentOffset;
        mSheetView.layout(padLeft, sheetTop, right, sheetBottom);

        int contentTop = padTop + mCurrentOffset;
        int contentBottom = contentTop + mContentView.getMeasuredHeight();
        mContentView.layout(padLeft, contentTop, right, contentBottom);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();

        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
            mDragHelper.cancel();
            resetTouchTracking();
            return false;
        }

        if (action == MotionEvent.ACTION_DOWN) {
            mDownPointerId = ev.getPointerId(0);
            mDownX = ev.getX();
            mDownY = ev.getY();
            mHorizontalScrollLocked = false;
            mTouchInSheet = mIsOpen && isPointInView(mSheetView, ev.getRawX(), ev.getRawY());
            mTouchInScrollingList = mTouchInSheet
                    && isPointInView(mScrollingChild, ev.getRawX(), ev.getRawY());
            mTouchInDragZone = isPointInView(mDragHandleZone, ev.getRawX(), ev.getRawY());
            if (mTouchInDragZone || mTouchInSheet) {
                mActiveMaxOffset = mSheetHeight;
                return mDragHelper.shouldInterceptTouchEvent(ev);
            }
            return false;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            if (mHorizontalScrollLocked || (!mTouchInDragZone && !mTouchInSheet)) {
                return false;
            }
            int idx = ev.findPointerIndex(mDownPointerId);
            if (idx < 0) return false;

            float dx = ev.getX(idx) - mDownX;
            float dy = ev.getY(idx) - mDownY;

            // Preserve horizontal scrolling inside EditText's HorizontalScrollView.
            if (mTouchInDragZone && Math.abs(dx) > mTouchSlop && Math.abs(dx) > Math.abs(dy)) {
                mHorizontalScrollLocked = true;
                return false;
            }

            // If user starts inside the visible RecyclerView, let nested scrolling handle it first.
            if (mTouchInScrollingList) {
                return false;
            }

            boolean isVerticalIntent = Math.abs(dy) > mTouchSlop && Math.abs(dy) > Math.abs(dx);
            boolean validDirection = (!mIsOpen && dy > 0) || (mIsOpen && dy < 0);
            if (isVerticalIntent && validDirection) {
                return mDragHelper.shouldInterceptTouchEvent(ev);
            }
            return false;
        }

        if ((mTouchInDragZone || (mTouchInSheet && !mTouchInScrollingList)) && !mHorizontalScrollLocked) {
            return mDragHelper.shouldInterceptTouchEvent(ev);
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!mTouchInDragZone && !mTouchInSheet && mDragHelper.getViewDragState() == ViewDragHelper.STATE_IDLE) {
            return false;
        }
        mDragHelper.processTouchEvent(ev);
        if (ev.getActionMasked() == MotionEvent.ACTION_UP
                || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            resetTouchTracking();
        }
        return true;
    }

    @Override
    public void computeScroll() {
        if (mDragHelper.continueSettling(true)) {
            ViewCompat.postInvalidateOnAnimation(this);
        }
    }

    // ── NestedScrollingParent3 (for smooth RecyclerView -> TopSheet collapse) ──

    @Override
    public boolean onStartNestedScroll(@NonNull View child, @NonNull View target, int axes, int type) {
        return type == ViewCompat.TYPE_TOUCH
                && mIsOpen
                && (axes & ViewCompat.SCROLL_AXIS_VERTICAL) != 0;
    }

    @Override
    public void onNestedScrollAccepted(@NonNull View child, @NonNull View target, int axes, int type) {
        mNestedScrollingHelper.onNestedScrollAccepted(child, target, axes, type);
        mIsNestedScrolling = true;
        mNestedDragStartedFromOpen = mIsOpen;
        mActiveMaxOffset = mSheetHeight;
        mDragHelper.abort();
    }

    @Override
    public void onNestedPreScroll(@NonNull View target, int dx, int dy, @NonNull int[] consumed, int type) {
        if (type != ViewCompat.TYPE_TOUCH || dy == 0) return;

        boolean draggingUp = dy > 0;
        boolean listAtBottom = !target.canScrollVertically(1);
        boolean partiallyCollapsed = mCurrentOffset < mActiveMaxOffset;

        if ((draggingUp && listAtBottom) || (!draggingUp && partiallyCollapsed)) {
            int oldOffset = mCurrentOffset;
            int newOffset = clampOffset(oldOffset - dy, mActiveMaxOffset);
            int delta = oldOffset - newOffset;
            if (delta != 0) {
                applyOffset(newOffset);
                consumed[1] = delta;
            }
        }
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed,
                               int dxUnconsumed, int dyUnconsumed, int type, @NonNull int[] consumed) {
        // Unconsumed upward overscroll is already handled in onNestedPreScroll.
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed,
                               int dxUnconsumed, int dyUnconsumed, int type) {}

    @Override
    public void onStopNestedScroll(@NonNull View target, int type) {
        mNestedScrollingHelper.onStopNestedScroll(target, type);
        if (!mIsNestedScrolling) return;
        mIsNestedScrolling = false;

        if (mCurrentOffset > 0 && mCurrentOffset < mActiveMaxOffset) {
            boolean shouldOpen = decideTargetOpen(mCurrentOffset, 0f, mNestedDragStartedFromOpen);
            setOpenInternal(shouldOpen, true);
        } else {
            boolean nowOpen = mCurrentOffset > 0;
            if (mIsOpen != nowOpen) {
                mIsOpen = nowOpen;
                notifyListener();
            }
            mSheetView.setVisibility(mIsOpen ? View.VISIBLE : View.INVISIBLE);
        }
    }

    @Override
    public int getNestedScrollAxes() {
        return mNestedScrollingHelper.getNestedScrollAxes();
    }

    // ── State persistence across rotation ──

    @Nullable
    @Override
    protected Parcelable onSaveInstanceState() {
        Parcelable superState = super.onSaveInstanceState();
        SavedState state = new SavedState(superState);
        state.isOpen = mIsOpen;
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) {
            super.onRestoreInstanceState(state);
            return;
        }
        SavedState saved = (SavedState) state;
        super.onRestoreInstanceState(saved.getSuperState());
        mIsOpen = saved.isOpen;
        requestLayout();
    }

    // ── Internal helpers ──

    private void applyOffset(int newOffset) {
        int clamped = clampOffset(newOffset, mActiveMaxOffset);
        int dy = clamped - mCurrentOffset;
        if (dy == 0) return;

        mCurrentOffset = clamped;
        int padTop = getPaddingTop();

        ViewCompat.offsetTopAndBottom(mSheetView, (padTop + mCurrentOffset - mSheetHeight) - mSheetView.getTop());
        ViewCompat.offsetTopAndBottom(mContentView, (padTop + mCurrentOffset) - mContentView.getTop());

        mSheetView.setVisibility(mCurrentOffset > 0 ? View.VISIBLE : View.INVISIBLE);
    }

    private boolean decideTargetOpen(int offset, float yVel, boolean originOpen) {
        if (mActiveMaxOffset <= 0) return false;
        if (Math.abs(yVel) > FLING_VELOCITY_THRESHOLD) {
            return yVel > 0f;
        }
        float fraction = (float) offset / mActiveMaxOffset;
        return originOpen
                ? fraction > (1f - SNAP_FRACTION)
                : fraction >= SNAP_FRACTION;
    }

    private int clampOffset(int value, int maxOffset) {
        return Math.max(0, Math.min(value, maxOffset));
    }

    private boolean isPointInView(@Nullable View view, float rawX, float rawY) {
        if (view == null || view.getVisibility() != View.VISIBLE) return false;
        int[] loc = new int[2];
        view.getLocationOnScreen(loc);
        return rawX >= loc[0] && rawX <= loc[0] + view.getWidth()
                && rawY >= loc[1] && rawY <= loc[1] + view.getHeight();
    }

    private void resetTouchTracking() {
        mTouchInDragZone = false;
        mTouchInSheet = false;
        mTouchInScrollingList = false;
        mHorizontalScrollLocked = false;
        mDownPointerId = MotionEvent.INVALID_POINTER_ID;
    }

    private void notifyListener() {
        if (mListener != null) {
            mListener.onStateChanged(mIsOpen);
        }
    }

    private class DragCallback extends ViewDragHelper.Callback {
        private boolean mOriginOpen = false;

        @Override
        public boolean tryCaptureView(@NonNull View child, int pointerId) {
            if (mSheetHeight <= 0) return false;
            boolean canCaptureContent = child == mContentView && mTouchInDragZone;
            boolean canCaptureSheet = child == mSheetView && mIsOpen;
            if (canCaptureContent || canCaptureSheet) {
                mOriginOpen = mIsOpen;
                mActiveMaxOffset = mSheetHeight;
                mSheetView.setVisibility(View.VISIBLE);
                return true;
            }
            return false;
        }

        @Override
        public int clampViewPositionVertical(@NonNull View child, int top, int dy) {
            int padTop = getPaddingTop();
            if (child == mContentView) {
                return padTop + clampOffset(top - padTop, mActiveMaxOffset);
            } else {
                int minTop = padTop - mSheetHeight;
                int maxTop = padTop + mActiveMaxOffset - mSheetHeight;
                return Math.max(minTop, Math.min(top, maxTop));
            }
        }

        @Override
        public int getViewVerticalDragRange(@NonNull View child) {
            return mActiveMaxOffset;
        }

        @Override
        public void onViewPositionChanged(@NonNull View changedView, int left, int top, int dx, int dy) {
            int padTop = getPaddingTop();
            if (changedView == mContentView) {
                mCurrentOffset = clampOffset(top - padTop, mActiveMaxOffset);
                int targetSheetTop = padTop + mCurrentOffset - mSheetHeight;
                ViewCompat.offsetTopAndBottom(mSheetView, targetSheetTop - mSheetView.getTop());
            } else {
                mCurrentOffset = clampOffset(top - padTop + mSheetHeight, mActiveMaxOffset);
                int targetContentTop = padTop + mCurrentOffset;
                ViewCompat.offsetTopAndBottom(mContentView, targetContentTop - mContentView.getTop());
            }
            mSheetView.setVisibility(mCurrentOffset > 0 ? View.VISIBLE : View.INVISIBLE);
        }

        @Override
        public void onViewReleased(@NonNull View releasedChild, float xvel, float yvel) {
            boolean shouldOpen = decideTargetOpen(mCurrentOffset, yvel, mOriginOpen);
            mIsOpen = shouldOpen;
            int targetOffset = shouldOpen ? mActiveMaxOffset : 0;

            int settleTop = (releasedChild == mContentView)
                    ? getPaddingTop() + targetOffset
                    : getPaddingTop() + targetOffset - mSheetHeight;

            if (mDragHelper.settleCapturedViewAt(getPaddingLeft(), settleTop)) {
                ViewCompat.postInvalidateOnAnimation(TopSheetContainer.this);
            } else {
                applyOffset(targetOffset);
                mSheetView.setVisibility(shouldOpen ? View.VISIBLE : View.INVISIBLE);
            }
            notifyListener();
        }

        @Override
        public void onViewDragStateChanged(int state) {
            if (state == ViewDragHelper.STATE_IDLE) {
                mActiveMaxOffset = mSheetHeight;
                boolean settledOpen = mCurrentOffset > 0 && mSheetHeight > 0;
                if (mIsOpen != settledOpen) {
                    mIsOpen = settledOpen;
                    notifyListener();
                }
                if (!mIsOpen) {
                    mSheetView.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    private static class SavedState extends BaseSavedState {
        boolean isOpen;

        SavedState(Parcelable superState) {
            super(superState);
        }

        SavedState(Parcel source) {
            super(source);
            isOpen = source.readInt() != 0;
        }

        @Override
        public void writeToParcel(Parcel out, int flags) {
            super.writeToParcel(out, flags);
            out.writeInt(isOpen ? 1 : 0);
        }

        public static final Creator<SavedState> CREATOR = new Creator<SavedState>() {
            @Override
            public SavedState createFromParcel(Parcel in) {
                return new SavedState(in);
            }

            @Override
            public SavedState[] newArray(int size) {
                return new SavedState[size];
            }
        };
    }
}
