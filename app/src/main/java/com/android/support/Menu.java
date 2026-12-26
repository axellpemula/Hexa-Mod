//Please don't replace listeners with lambda!

package com.android.support;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Service;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.DigitsKeyListener;
import android.util.Base64;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.widget.RelativeLayout.ALIGN_PARENT_LEFT;
import static android.widget.RelativeLayout.ALIGN_PARENT_RIGHT;

public class Menu {
    //********** Hexa Mods theme tokens (dark glass) **********//
    public static final String TAG = "HexaMods"; //Tag for logcat
    public static final String TOAST_PREFIX = "Hexa Mods: ";

    // Panel   #12141A @ 92%  -> 0xEB12141A
    // Kartu   #1A1D24 @ 96%  -> 0xF51A1D24
    // Border  #2A2F3A @ 40%  -> 0x662A2F3A
    // Aksen ON #3DDC84
    // Track slider #FFFFFF @ 25% -> 0x40FFFFFF
    // Teks dim #FFFFFF @ 60% -> 0x99FFFFFF
    int TEXT_COLOR = Color.parseColor("#FFFFFF");          // teks utama
    int TEXT_COLOR_2 = Color.parseColor("#FFFFFF");        // teks utama
    int TEXT_DIM = 0x99FFFFFF;                             // teks dim 60%
    int CATEGORY_COLOR = Color.parseColor("#A8B0BF");      // teks kategori
    int ACCENT_ON = Color.parseColor("#3DDC84");           // aksen ON
    int BTN_COLOR = 0xF51A1D24;                            // kartu
    int MENU_BG_COLOR = 0xEB12141A;                        // panel 92%
    int MENU_FEATURE_BG_COLOR = Color.TRANSPARENT;         // scroll transparan (kartu menyediakan kontras)
    int CARD_COLOR = 0xF51A1D24;                           // kartu 96%
    int CARD_BORDER = 0x662A2F3A;                          // border 40%
    int TRACK_SLIDER = 0x40FFFFFF;                         // track slider 25%
    int MENU_WIDTH = 320;
    int MENU_HEIGHT = 240;
    int POS_X = 0;
    int POS_Y = 100;

    float MENU_CORNER = 24f;   // radius panel 24dp
    float CARD_CORNER = 999f;  // radius kartu pill
    int ICON_SIZE = 46;
    float ICON_ALPHA = 0.7f;
    int ToggleON = ACCENT_ON;
    int ToggleOFF = 0x40FFFFFF;
    int BtnON = ACCENT_ON;
    int BtnOFF = 0x66FFFFFF;
    int CategoryBG = Color.TRANSPARENT;
    int SeekBarColor = ACCENT_ON;
    int SeekBarProgressColor = ACCENT_ON;
    int CheckBoxColor = ACCENT_ON;
    int RadioColor = ACCENT_ON;
    String NumberTxtColor = "#3DDC84";
    int CARD_SPACING = 10;      // jarak antar kartu (dp)
    int PAD_H = 16;             // padding horizontal standar (dp)
    //********************************************************************//

    RelativeLayout mCollapsed, mRootContainer;
    LinearLayout mExpanded, mods, mSettings, mCollapse;
    LinearLayout.LayoutParams scrlLLExpanded, scrlLL;
    WindowManager mWindowManager;
    WindowManager.LayoutParams vmParams;
    ImageView startimage;
    FrameLayout rootFrame;
    ScrollView scrollView;
    boolean stopChecking, overlayRequired;
    Context getContext;

    //initialize methods from the native library
    native void Init(Context context, TextView title, TextView subTitle);

    native String Icon();

    native String IconWebViewData();

    native String[] GetFeatureList();

    native String[] SettingsList();

    native boolean IsGameLibLoaded();

    //Here we write the code for our Menu
    // Reference: https://www.androidhive.info/2016/11/android-floating-widget-like-facebook-chat-head/
    public Menu(Context context) {

        getContext = context;
        Preferences.context = context;
        rootFrame = new FrameLayout(context); // Global markup
        rootFrame.setOnTouchListener(onTouchListener());
        mRootContainer = new RelativeLayout(context); // Markup on which two markups of the icon and the menu itself will be placed
        mCollapsed = new RelativeLayout(context); // Markup of the icon (when the menu is minimized)
        mCollapsed.setVisibility(View.VISIBLE);
        mCollapsed.setAlpha(ICON_ALPHA);

        //********** The box of the mod menu (dark glass panel) **********
        mExpanded = new LinearLayout(context);
        mExpanded.setVisibility(View.GONE);
        mExpanded.setOrientation(LinearLayout.VERTICAL);
        mExpanded.setPadding(dp(12), dp(8), dp(12), dp(10));
        mExpanded.setLayoutParams(new LinearLayout.LayoutParams(dp(MENU_WIDTH), WRAP_CONTENT));
        GradientDrawable gdMenuBody = new GradientDrawable();
        gdMenuBody.setCornerRadius(dpf(MENU_CORNER)); // radius 24dp
        gdMenuBody.setColor(MENU_BG_COLOR);           // #12141A @ 92%
        gdMenuBody.setStroke(dp(1), CARD_BORDER);     // #2A2F3A @ 40%
        mExpanded.setBackground(gdMenuBody);

        //********** The icon to open mod menu **********
        startimage = new ImageView(context);
        startimage.setLayoutParams(new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        int applyDimension = (int) TypedValue.applyDimension(1, ICON_SIZE, context.getResources().getDisplayMetrics()); //Icon size
        startimage.getLayoutParams().height = applyDimension;
        startimage.getLayoutParams().width = applyDimension;
        startimage.setScaleType(ImageView.ScaleType.FIT_XY);
        byte[] decode = Base64.decode(Icon(), 0);
        startimage.setImageBitmap(BitmapFactory.decodeByteArray(decode, 0, decode.length));
        ((ViewGroup.MarginLayoutParams) startimage.getLayoutParams()).topMargin = convertDipToPixels(10);
        startimage.setOnTouchListener(onTouchListener());
        startimage.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                mCollapsed.setVisibility(View.GONE);
                mExpanded.setVisibility(View.VISIBLE);
            }
        });

        //********** The icon in Webview to open mod menu **********
        WebView wView = new WebView(context);
        wView.setLayoutParams(new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        int applyDimension2 = (int) TypedValue.applyDimension(1, ICON_SIZE, context.getResources().getDisplayMetrics());
        wView.getLayoutParams().height = applyDimension2;
        wView.getLayoutParams().width = applyDimension2;
        wView.loadData("<html>" +
                "<head></head>" +
                "<body style=\"margin: 0; padding: 0\">" +
                "<img src=\"" + IconWebViewData() + "\" width=\"" + ICON_SIZE + "\" height=\"" + ICON_SIZE + "\" >" +
                "</body>" +
                "</html>", "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setAlpha(ICON_ALPHA);
        wView.getSettings().setCacheMode(android.webkit.WebSettings.LOAD_NO_CACHE);
        wView.setOnTouchListener(onTouchListener());

        //********** Settings icon (gear) **********
        TextView settings = new TextView(context); //Android 5 can't show ⚙, instead show other icon instead
        settings.setText(Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M ? "⚙" : "\uD83D\uDD27");
        settings.setTextColor(TEXT_DIM);
        settings.setTypeface(Typeface.DEFAULT_BOLD);
        settings.setTextSize(18.0f);
        RelativeLayout.LayoutParams rlsettings = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rlsettings.addRule(ALIGN_PARENT_RIGHT);
        settings.setLayoutParams(rlsettings);
        settings.setOnClickListener(new View.OnClickListener() {
            boolean settingsOpen;

            @Override
            public void onClick(View v) {
                try {
                    settingsOpen = !settingsOpen;
                    if (settingsOpen) {
                        scrollView.removeView(mods);
                        scrollView.addView(mSettings);
                        scrollView.scrollTo(0, 0);
                    } else {
                        scrollView.removeView(mSettings);
                        scrollView.addView(mods);
                    }
                } catch (IllegalStateException e) {
                }
            }
        });

        //********** Settings **********
        mSettings = new LinearLayout(context);
        mSettings.setOrientation(LinearLayout.VERTICAL);
        featureList(SettingsList(), mSettings);

        //********** Header: drag handle **********
        View dragHandle = new View(context);
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(36), dp(4));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.bottomMargin = dp(8);
        dragHandle.setLayoutParams(handleParams);
        GradientDrawable gdHandle = new GradientDrawable();
        gdHandle.setCornerRadius(dp(2));
        gdHandle.setColor(TRACK_SLIDER);
        dragHandle.setBackground(gdHandle);
        dragHandle.setOnTouchListener(onTouchListener()); // drag handle menggerakkan panel

        //********** Header: judul + badge PRO + kanan "By Hexa" + gear **********
        RelativeLayout headerRow = new RelativeLayout(context);
        headerRow.setPadding(dp(PAD_H), dp(2), dp(PAD_H), dp(4));
        headerRow.setVerticalGravity(Gravity.CENTER_VERTICAL);
        headerRow.setOnTouchListener(onTouchListener()); // header juga bisa drag

        // kiri: judul + badge
        LinearLayout titleBox = new LinearLayout(context);
        titleBox.setOrientation(LinearLayout.HORIZONTAL);
        titleBox.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(context);
        title.setTextColor(TEXT_COLOR);
        title.setTextSize(18.0f);
        title.setTypeface(null, Typeface.BOLD);
        titleBox.addView(title);

        TextView badgePro = new TextView(context);
        badgePro.setText("PRO");
        badgePro.setTextColor(Color.parseColor("#12141A"));
        badgePro.setTextSize(10.0f);
        badgePro.setTypeface(null, Typeface.BOLD);
        badgePro.setPadding(dp(8), dp(2), dp(8), dp(2));
        LinearLayout.LayoutParams proParams = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        proParams.leftMargin = dp(8);
        badgePro.setLayoutParams(proParams);
        GradientDrawable gdBadge = new GradientDrawable();
        gdBadge.setCornerRadius(dp(999));
        gdBadge.setColor(ACCENT_ON);
        badgePro.setBackground(gdBadge);
        titleBox.addView(badgePro);

        RelativeLayout.LayoutParams rlTitleBox = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rlTitleBox.addRule(ALIGN_PARENT_LEFT);
        titleBox.setLayoutParams(rlTitleBox);

        // kanan: By Hexa + gear
        TextView byHexa = new TextView(context);
        byHexa.setText("By Hexa");
        byHexa.setTextColor(TEXT_DIM);
        byHexa.setTextSize(12.0f);
        RelativeLayout.LayoutParams rlBy = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rlBy.addRule(ALIGN_PARENT_RIGHT);
        rlBy.addRule(RelativeLayout.LEFT_OF, settings.getId());
        byHexa.setLayoutParams(rlBy);

        headerRow.addView(titleBox);
        headerRow.addView(byHexa);
        headerRow.addView(settings);

        //********** Tagline (marquee dim) **********
        TextView subTitle = new TextView(context);
        subTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        subTitle.setMarqueeRepeatLimit(-1);
        subTitle.setSingleLine(true);
        subTitle.setSelected(true);
        subTitle.setTextColor(TEXT_DIM);
        subTitle.setTextSize(10.0f);
        subTitle.setGravity(Gravity.CENTER);
        subTitle.setPadding(dp(PAD_H), 0, dp(PAD_H), dp(6));

        //********** Mod menu feature list **********
        scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false); // tidak ada scrollbar terlihat
        scrollView.setHorizontalScrollBarEnabled(false);
        scrlLL = new LinearLayout.LayoutParams(MATCH_PARENT, dp(MENU_HEIGHT));
        scrlLLExpanded = new LinearLayout.LayoutParams(mExpanded.getLayoutParams());
        scrlLLExpanded.weight = 1.0f;
        scrollView.setLayoutParams(Preferences.isExpanded ? scrlLLExpanded : scrlLL);
        scrollView.setBackgroundColor(MENU_FEATURE_BG_COLOR);
        mods = new LinearLayout(context);
        mods.setOrientation(LinearLayout.VERTICAL);
        mods.setPadding(dp(4), 0, dp(4), 0);

        //********** Footer: HIDE / KILL / Minimize **********
        RelativeLayout footerRow = new RelativeLayout(context);
        footerRow.setPadding(dp(PAD_H), dp(2), dp(PAD_H), dp(4));
        footerRow.setVerticalGravity(Gravity.CENTER);

        Button hideBtn = footerButton(context, "HIDE");
        RelativeLayout.LayoutParams lParamsHideBtn = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lParamsHideBtn.addRule(ALIGN_PARENT_LEFT);
        hideBtn.setLayoutParams(lParamsHideBtn);
        hideBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                mCollapsed.setVisibility(View.VISIBLE);
                mCollapsed.setAlpha(0);
                mExpanded.setVisibility(View.GONE);
                Toast.makeText(view.getContext(), TOAST_PREFIX + "Ikon disembunyikan. Ingat posisi ikon terakhir", Toast.LENGTH_LONG).show();
            }
        });
        hideBtn.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View view) {
                Toast.makeText(view.getContext(), TOAST_PREFIX + "Menu dimatikan", Toast.LENGTH_LONG).show();
                rootFrame.removeView(mRootContainer);
                mWindowManager.removeView(rootFrame);
                return false;
            }
        });

        Button killBtn = footerButton(context, "KILL");
        RelativeLayout.LayoutParams lParamsKillBtn = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lParamsKillBtn.addRule(RelativeLayout.CENTER_HORIZONTAL);
        killBtn.setLayoutParams(lParamsKillBtn);
        killBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                Toast.makeText(view.getContext(), TOAST_PREFIX + "Menu dimatikan", Toast.LENGTH_LONG).show();
                rootFrame.removeView(mRootContainer);
                mWindowManager.removeView(rootFrame);
            }
        });

        Button minimizeBtn = footerButton(context, "Minimize");
        RelativeLayout.LayoutParams lParamsMinBtn = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lParamsMinBtn.addRule(ALIGN_PARENT_RIGHT);
        minimizeBtn.setLayoutParams(lParamsMinBtn);
        minimizeBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                // Minimize: panel ke ikon mengambang
                mCollapsed.setVisibility(View.VISIBLE);
                mCollapsed.setAlpha(ICON_ALPHA);
                mExpanded.setVisibility(View.GONE);
            }
        });
        minimizeBtn.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View view) {
                // Long-press Minimize: auto size vertikal (sama dengan setting -3)
                boolean next = !Preferences.isExpanded;
                Preferences.isExpanded = next;
                Preferences.with(getContext).writeBoolean(-3, next);
                scrollView.setLayoutParams(next ? scrlLLExpanded : scrlLL);
                Toast.makeText(view.getContext(), TOAST_PREFIX + (next ? "Auto size vertikal: On" : "Auto size vertikal: Off"), Toast.LENGTH_SHORT).show();
                return false;
            }
        });

        footerRow.addView(hideBtn);
        footerRow.addView(killBtn);
        footerRow.addView(minimizeBtn);

        //********** Adding view components **********
        mRootContainer.addView(mCollapsed);
        mRootContainer.addView(mExpanded);
        if (IconWebViewData() != null) {
            mCollapsed.addView(wView);
        } else {
            mCollapsed.addView(startimage);
        }
        mExpanded.addView(dragHandle);
        mExpanded.addView(headerRow);
        mExpanded.addView(subTitle);
        scrollView.addView(mods);
        mExpanded.addView(scrollView);
        mExpanded.addView(footerRow);

        Init(context, title, subTitle);
    }

    // Footer text-button bergaya dim
    private Button footerButton(Context context, String text) {
        Button b = new Button(context);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(TEXT_DIM);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setTextSize(13.0f);
        return b;
    }

    // Kartu pill pembungkus setiap baris fitur (radius 999, jarak 10dp, padding 16dp)
    private LinearLayout featureCard() {
        LinearLayout card = new LinearLayout(getContext);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(PAD_H), dp(6), dp(PAD_H), dp(6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        lp.setMargins(dp(6), dp(CARD_SPACING / 2), dp(6), dp(CARD_SPACING / 2));
        card.setLayoutParams(lp);
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dpf(CARD_CORNER));
        gd.setColor(CARD_COLOR);
        gd.setStroke(dp(1), CARD_BORDER);
        card.setBackground(gd);
        return card;
    }

    public void ShowMenu() {
        rootFrame.addView(mRootContainer);

        final Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            boolean viewLoaded = false;

            @Override
            public void run() {
                //If the save preferences is enabled, it will check if game lib is loaded before starting menu
                if (Preferences.loadPref && !IsGameLibLoaded() && !stopChecking) {
                    if (!viewLoaded) {
                        Category(mods, "Save preferences aktif. Menunggu lib game dimuat...\n\nForce load mungkin perlu re-aktivasi fitur");
                        Button(mods, -100, "Force load menu");
                        viewLoaded = true;
                    }
                    handler.postDelayed(this, 600);
                } else {
                    mods.removeAllViews();
                    featureList(GetFeatureList(), mods);
                }
            }
        }, 500);
    }

    @SuppressLint("WrongConstant")
    public void SetWindowManagerWindowService() {
        //Variable to check later if the phone supports Draw over other apps permission
        int iparams = Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O ? 2038 : 2002;
        vmParams = new WindowManager.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, iparams, 8, -3);
        vmParams.gravity = 51;
        vmParams.x = POS_X;
        vmParams.y = POS_Y;

        mWindowManager = (WindowManager) getContext.getSystemService(getContext.WINDOW_SERVICE);
        mWindowManager.addView(rootFrame, vmParams);

        overlayRequired = true;
    }

    @SuppressLint("WrongConstant")
    public void SetWindowManagerActivity() {
        vmParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                POS_X,//initialX
                POS_Y,//initialy
                WindowManager.LayoutParams.TYPE_APPLICATION,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_OVERSCAN |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                        WindowManager.LayoutParams.FLAG_SPLIT_TOUCH,
                PixelFormat.TRANSPARENT
        );
        vmParams.gravity = 51;
        vmParams.x = POS_X;
        vmParams.y = POS_Y;

        mWindowManager = ((Activity) getContext).getWindowManager();
        mWindowManager.addView(rootFrame, vmParams);
    }

    private View.OnTouchListener onTouchListener() {
        return new View.OnTouchListener() {
            final View collapsedView = mCollapsed;
            final View expandedView = mExpanded;
            private float initialTouchX, initialTouchY;
            private int initialX, initialY;

            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = vmParams.x;
                        initialY = vmParams.y;
                        initialTouchX = motionEvent.getRawX();
                        initialTouchY = motionEvent.getRawY();
                        return true;
                    case MotionEvent.ACTION_UP:
                        int rawX = (int) (motionEvent.getRawX() - initialTouchX);
                        int rawY = (int) (motionEvent.getRawY() - initialTouchY);
                        mExpanded.setAlpha(1f);
                        mCollapsed.setAlpha(1f);
                        if (rawX < 10 && rawY < 10 && isViewCollapsed()) {
                            try {
                                collapsedView.setVisibility(View.GONE);
                                expandedView.setVisibility(View.VISIBLE);
                            } catch (NullPointerException e) {

                            }
                        }
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        mExpanded.setAlpha(0.5f);
                        mCollapsed.setAlpha(0.5f);
                        vmParams.x = initialX + ((int) (motionEvent.getRawX() - initialTouchX));
                        vmParams.y = initialY + ((int) (motionEvent.getRawY() - initialTouchY));
                        mWindowManager.updateViewLayout(rootFrame, vmParams);
                        return true;
                    default:
                        return false;
                }
            }
        };
    }

    private void featureList(String[] listFT, LinearLayout linearLayout) {
        int featNum, subFeat = 0;
        LinearLayout llBak = linearLayout;

        for (int i = 0; i < listFT.length; i++) {
            boolean switchedOn = false;
            String feature = listFT[i];
            if (feature.contains("_True")) {
                switchedOn = true;
                feature = feature.replaceFirst("_True", "");
            }

            linearLayout = llBak;
            if (feature.contains("CollapseAdd_")) {
                linearLayout = mCollapse;
                feature = feature.replaceFirst("CollapseAdd_", "");
            }
            String[] str = feature.split("_");

            //Assign feature number
            if (TextUtils.isDigitsOnly(str[0]) || str[0].matches("-[0-9]*")) {
                featNum = Integer.parseInt(str[0]);
                feature = feature.replaceFirst(str[0] + "_", "");
                subFeat++;
            } else {
                //Subtract feature number. We don't want to count ButtonLink, Category, RichTextView and RichWebView
                featNum = i - subFeat;
            }
            String[] strSplit = feature.split("_");
            switch (strSplit[0]) {
                case "Toggle":
                    Switch(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "SeekBar":
                    SeekBar(linearLayout, featNum, strSplit[1], Integer.parseInt(strSplit[2]), Integer.parseInt(strSplit[3]));
                    break;
                case "Button":
                    Button(linearLayout, featNum, strSplit[1]);
                    break;
                case "ButtonOnOff":
                    ButtonOnOff(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "Spinner":
                    TextView(linearLayout, strSplit[1]);
                    Spinner(linearLayout, featNum, strSplit[1], strSplit[2]);
                    break;
                case "InputText":
                    InputText(linearLayout, featNum, strSplit[1]);
                    break;
                case "InputValue":
                    if (strSplit.length == 3)
                        InputNum(linearLayout, featNum, strSplit[2], Integer.parseInt(strSplit[1]));
                    if (strSplit.length == 2)
                        InputNum(linearLayout, featNum, strSplit[1], 0);
                    break;
                case "CheckBox":
                    CheckBox(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "RadioButton":
                    RadioButton(linearLayout, featNum, strSplit[1], strSplit[2]);
                    break;
                case "Collapse":
                    Collapse(linearLayout, strSplit[1], switchedOn);
                    subFeat++;
                    break;
                case "ButtonLink":
                    subFeat++;
                    ButtonLink(linearLayout, strSplit[1], strSplit[2]);
                    break;
                case "Category":
                    subFeat++;
                    Category(linearLayout, strSplit[1]);
                    break;
                case "RichTextView":
                    subFeat++;
                    TextView(linearLayout, strSplit[1]);
                    break;
                case "RichWebView":
                    subFeat++;
                    WebTextView(linearLayout, strSplit[1]);
                    break;
            }
        }
    }

    //********** Switch dua segmen "Off | On" (dark glass) **********
    private void Switch(LinearLayout linLayout, final int featNum, final String featName, boolean swiOn) {
        final LinearLayout card = featureCard();

        // Baris: nama fitur kiri, switch kanan
        LinearLayout row = new LinearLayout(getContext);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView name = new TextView(getContext);
        name.setText(featName);
        name.setTextColor(TEXT_COLOR);
        name.setTextSize(14.0f);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        name.setLayoutParams(nameParams);
        row.addView(name);

        final LinearLayout segSwitch = new LinearLayout(getContext);
        segSwitch.setOrientation(LinearLayout.HORIZONTAL);
        segSwitch.setGravity(Gravity.CENTER);
        GradientDrawable gdTrack = new GradientDrawable();
        gdTrack.setCornerRadius(dp(999));
        gdTrack.setColor(TRACK_SLIDER); // #FFFFFF @ 25%
        segSwitch.setBackground(gdTrack);
        int pad = dp(2);
        segSwitch.setPadding(pad, pad, pad, pad);

        final TextView segOff = segLabel("Off");
        final TextView segOn = segLabel("On");
        segOff.setPadding(dp(12), dp(3), dp(12), dp(3));
        segOn.setPadding(dp(12), dp(3), dp(12), dp(3));
        segSwitch.addView(segOff);
        segSwitch.addView(segOn);

        final boolean[] isOn = {Preferences.loadPrefBool(featName, featNum, swiOn)};
        final int fn = featNum;
        final String fname = featName;

        segSwitch.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                isOn[0] = !isOn[0];
                paintSegments(segOff, segOn, isOn[0]);
                Preferences.changeFeatureBool(fname, fn, isOn[0]);
                switch (fn) {
                    case -1: //Save perferences
                        Preferences.with(segSwitch.getContext()).writeBoolean(-1, isOn[0]);
                        if (isOn[0] == false)
                            Preferences.with(segSwitch.getContext()).clear(); //Clear perferences if switched off
                        break;
                    case -3:
                        Preferences.isExpanded = isOn[0];
                        scrollView.setLayoutParams(isOn[0] ? scrlLLExpanded : scrlLL);
                        break;
                }
            }
        });

        paintSegments(segOff, segOn, isOn[0]);
        row.addView(segSwitch);
        card.addView(row);
        linLayout.addView(card);
    }

    private TextView segLabel(String text) {
        TextView t = new TextView(getContext);
        t.setText(text);
        t.setTextSize(12.0f);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(TEXT_DIM);
        return t;
    }

    private void paintSegments(TextView segOff, TextView segOn, boolean on) {
        GradientDrawable gdOn = new GradientDrawable();
        gdOn.setCornerRadius(dp(999));
        gdOn.setColor(ACCENT_ON); // pill hijau
        GradientDrawable gdOff = new GradientDrawable();
        gdOff.setCornerRadius(dp(999));
        gdOff.setColor(BtnOFF);   // segmen Off terang
        segOn.setBackground(on ? gdOn : null);
        segOn.setTextColor(on ? Color.WHITE : TEXT_DIM);
        segOff.setBackground(on ? null : gdOff);
        segOff.setTextColor(on ? TEXT_DIM : Color.WHITE);
    }

    private void SeekBar(LinearLayout linLayout, final int featNum, final String featName, final int min, int max) {
        int loadedProg = Preferences.loadPrefInt(featName, featNum);
        // Default UI 15 (rentang 1-100) saat belum ada nilai tersimpan
        int shownProg = (loadedProg == 0) ? 15 : loadedProg;

        final LinearLayout card = featureCard();
        LinearLayout linearLayout = new LinearLayout(getContext);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        linearLayout.setGravity(Gravity.CENTER);

        final TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + shownProg));
        textView.setTextColor(TEXT_COLOR);
        textView.setTextSize(14.0f);

        SeekBar seekBar = new SeekBar(getContext);
        seekBar.setPadding(0, dp(4), 0, dp(4));
        seekBar.setMax(max);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            seekBar.setMin(min); //setMin for Oreo and above
        seekBar.setProgress(shownProg);
        seekBar.getThumb().setColorFilter(SeekBarColor, PorterDuff.Mode.SRC_ATOP);
        // Track #FFFFFF @ 25%, progress aksen #3DDC84
        try {
            LayerDrawable progressDrawable = (LayerDrawable) seekBar.getProgressDrawable();
            progressDrawable.getDrawable(0).setColorFilter(TRACK_SLIDER, PorterDuff.Mode.SRC_ATOP);
            progressDrawable.getDrawable(1).setColorFilter(SeekBarProgressColor, PorterDuff.Mode.SRC_ATOP);
        } catch (ClassCastException | IndexOutOfBoundsException ex) {
            seekBar.getProgressDrawable().setColorFilter(SeekBarProgressColor, PorterDuff.Mode.SRC_ATOP);
        }
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            public void onStopTrackingTouch(SeekBar seekBar) {
            }

            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
                seekBar.setProgress(i < min ? min : i);
                Preferences.changeFeatureInt(featName, featNum, i < min ? min : i);
                textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + (i < min ? min : i)));
            }
        });
        linearLayout.addView(textView);
        linearLayout.addView(seekBar);
        card.addView(linearLayout);
        linLayout.addView(card);
    }

    private void Button(LinearLayout linLayout, final int featNum, final String featName) {
        final LinearLayout card = featureCard();
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        button.setLayoutParams(layoutParams);
        button.setTextColor(ACCENT_ON);
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setText(Html.fromHtml(featName));
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                switch (featNum) {
                    case -6:
                        scrollView.removeView(mSettings);
                        scrollView.addView(mods);
                        break;
                    case -100:
                        stopChecking = true;
                        break;
                }
                Preferences.changeFeatureInt(featName, featNum, 0);
            }
        });

        card.addView(button);
        linLayout.addView(card);
    }

    private void ButtonLink(LinearLayout linLayout, final String featName, final String url) {
        final LinearLayout card = featureCard();
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        button.setLayoutParams(layoutParams);
        button.setAllCaps(false);
        button.setTextColor(ACCENT_ON);
        button.setText(Html.fromHtml(featName));
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.setData(Uri.parse(url));
                getContext.startActivity(intent);
            }
        });
        card.addView(button);
        linLayout.addView(card);
    }

    private void ButtonOnOff(LinearLayout linLayout, final int featNum, String featName, boolean switchedOn) {
        final LinearLayout card = featureCard();
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        button.setLayoutParams(layoutParams);
        button.setTextColor(TEXT_COLOR);
        button.setAllCaps(false);

        final String finalfeatName = featName.replace("OnOff_", "");
        boolean isOn = Preferences.loadPrefBool(featName, featNum, switchedOn);
        if (isOn) {
            button.setText(Html.fromHtml(finalfeatName + ": ON"));
            button.setTextColor(ACCENT_ON);
            button.setBackgroundColor(Color.TRANSPARENT);
            isOn = false;
        } else {
            button.setText(Html.fromHtml(finalfeatName + ": OFF"));
            button.setTextColor(TEXT_DIM);
            button.setBackgroundColor(Color.TRANSPARENT);
            isOn = true;
        }
        final boolean finalIsOn = isOn;
        button.setOnClickListener(new View.OnClickListener() {
            boolean isOn = finalIsOn;

            public void onClick(View v) {
                Preferences.changeFeatureBool(finalfeatName, featNum, isOn);
                if (isOn) {
                    button.setText(Html.fromHtml(finalfeatName + ": ON"));
                    button.setTextColor(ACCENT_ON);
                    button.setBackgroundColor(Color.TRANSPARENT);
                    isOn = false;
                } else {
                    button.setText(Html.fromHtml(finalfeatName + ": OFF"));
                    button.setTextColor(TEXT_DIM);
                    button.setBackgroundColor(Color.TRANSPARENT);
                    isOn = true;
                }
            }
        });
        card.addView(button);
        linLayout.addView(card);
    }

    private void Spinner(LinearLayout linLayout, final int featNum, final String featName, final String list) {
        Log.d(TAG, "spinner " + featNum + " " + featName + " " + list);
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        final LinearLayout card = featureCard();
        LinearLayout linearLayout2 = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        linearLayout2.setOrientation(LinearLayout.VERTICAL);
        linearLayout2.setBackgroundColor(Color.TRANSPARENT);
        linearLayout2.setLayoutParams(layoutParams2);

        final Spinner spinner = new Spinner(getContext, Spinner.MODE_DROPDOWN);
        spinner.setLayoutParams(layoutParams2);
        spinner.getBackground().setColorFilter(1, PorterDuff.Mode.SRC_ATOP);
        ArrayAdapter aa = new ArrayAdapter(getContext, android.R.layout.simple_spinner_dropdown_item, lists);
        aa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(aa);
        spinner.setSelection(Preferences.loadPrefInt(featName, featNum));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                Preferences.changeFeatureInt(spinner.getSelectedItem().toString(), featNum, position);
                ((TextView) parentView.getChildAt(0)).setTextColor(TEXT_COLOR);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        linearLayout2.addView(spinner);
        card.addView(linearLayout2);
        linLayout.addView(card);
    }

    private void InputNum(LinearLayout linLayout, final int featNum, final String featName, final int maxValue) {
        final LinearLayout card = featureCard();
        final Button button = new Button(getContext);
        int num = Preferences.loadPrefInt(featName, featNum);
        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + ((num == 0) ? 1 : num) + "</font>"));
        button.setAllCaps(false);
        button.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        button.setTextColor(TEXT_COLOR);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder alertName = new AlertDialog.Builder(getContext);
                final EditText editText = new EditText(getContext);
                if (maxValue != 0)
                    editText.setHint("Max value: " + maxValue);
                editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                editText.setKeyListener(DigitsKeyListener.getInstance("0123456789-"));
                InputFilter[] FilterArray = new InputFilter[1];
                FilterArray[0] = new InputFilter.LengthFilter(10);
                editText.setFilters(FilterArray);
                editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                        }
                    }
                });
                editText.requestFocus();

                alertName.setTitle("Input number");
                alertName.setView(editText);
                LinearLayout layoutName = new LinearLayout(getContext);
                layoutName.setOrientation(LinearLayout.VERTICAL);
                layoutName.addView(editText);
                alertName.setView(layoutName);

                alertName.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        int num;
                        try {
                            num = Integer.parseInt(TextUtils.isEmpty(editText.getText().toString()) ? "0" : editText.getText().toString());
                            if (maxValue != 0 && num >= maxValue)
                                num = maxValue;
                        } catch (NumberFormatException ex) {
                            if (maxValue != 0)
                                num = maxValue;
                            else
                                num = 2147483640;
                        }

                        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + num + "</font>"));
                        Preferences.changeFeatureInt(featName, featNum, num);

                        editText.setFocusable(false);
                    }
                });

                alertName.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                    }
                });

                if (overlayRequired) {
                    AlertDialog dialog = alertName.create();
                    dialog.getWindow().setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dialog.show();
                } else {
                    alertName.show();
                }
            }
        });

        card.addView(button);
        linLayout.addView(card);
    }

    private void InputText(LinearLayout linLayout, final int featNum, final String featName) {
        final LinearLayout card = featureCard();
        final Button button = new Button(getContext);

        String string = Preferences.loadPrefString(featName, featNum);
        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + string + "</font>"));

        button.setAllCaps(false);
        button.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        button.setTextColor(TEXT_COLOR);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder alertName = new AlertDialog.Builder(getContext);

                final EditText editText = new EditText(getContext);
                editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                        }
                    }
                });
                editText.requestFocus();

                alertName.setTitle("Input text");
                alertName.setView(editText);
                LinearLayout layoutName = new LinearLayout(getContext);
                layoutName.setOrientation(LinearLayout.VERTICAL);
                layoutName.addView(editText);
                alertName.setView(layoutName);

                alertName.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        String str = editText.getText().toString();
                        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + str + "</font>"));
                        Preferences.changeFeatureString(featName, featNum, str);
                        editText.setFocusable(false);
                    }
                });

                alertName.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                    }
                });

                if (overlayRequired) {
                    AlertDialog dialog = alertName.create();
                    dialog.getWindow().setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dialog.show();
                } else {
                    alertName.show();
                }
            }
        });

        card.addView(button);
        linLayout.addView(card);
    }

    private void CheckBox(LinearLayout linLayout, final int featNum, final String featName, boolean switchedOn) {
        final LinearLayout card = featureCard();
        final CheckBox checkBox = new CheckBox(getContext);
        checkBox.setText(featName);
        checkBox.setTextColor(TEXT_COLOR);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            checkBox.setButtonTintList(ColorStateList.valueOf(CheckBoxColor));
        checkBox.setChecked(Preferences.loadPrefBool(featName, featNum, switchedOn));
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Preferences.changeFeatureBool(featName, featNum, isChecked);
            }
        });
        card.addView(checkBox);
        linLayout.addView(card);
    }

    private void RadioButton(LinearLayout linLayout, final int featNum, String featName, final String list) {
        final LinearLayout card = featureCard();
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        final TextView textView = new TextView(getContext);
        textView.setText(featName + ":");
        textView.setTextColor(TEXT_COLOR);

        final RadioGroup radioGroup = new RadioGroup(getContext);
        radioGroup.setPadding(0, dp(4), 0, dp(4));
        radioGroup.setOrientation(LinearLayout.VERTICAL);
        radioGroup.addView(textView);

        for (int i = 0; i < lists.size(); i++) {
            final RadioButton Radioo = new RadioButton(getContext);
            final String finalfeatName = featName, radioName = lists.get(i);
            View.OnClickListener first_radio_listener = new View.OnClickListener() {
                public void onClick(View v) {
                    textView.setText(Html.fromHtml(finalfeatName + ": <font color='" + NumberTxtColor + "'>" + radioName));
                    Preferences.changeFeatureInt(finalfeatName, featNum, radioGroup.indexOfChild(Radioo));
                }
            };
            Radioo.setText(lists.get(i));
            Radioo.setTextColor(TEXT_DIM);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
                Radioo.setButtonTintList(ColorStateList.valueOf(RadioColor));
            Radioo.setOnClickListener(first_radio_listener);
            radioGroup.addView(Radioo);
        }

        int index = Preferences.loadPrefInt(featName, featNum);
        if (index > 0) { //Preventing it to get an index less than 1. below 1 = null = crash
            textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + lists.get(index - 1)));
            ((RadioButton) radioGroup.getChildAt(index)).setChecked(true);
        }
        card.addView(radioGroup);
        linLayout.addView(card);
    }

    private void Collapse(LinearLayout linLayout, final String text, final boolean expanded) {
        LinearLayout.LayoutParams layoutParamsLL = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParamsLL.setMargins(dp(6), dp(CARD_SPACING / 2), dp(6), dp(CARD_SPACING / 2));

        LinearLayout collapse = new LinearLayout(getContext);
        collapse.setLayoutParams(layoutParamsLL);
        collapse.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout collapseSub = new LinearLayout(getContext);
        collapseSub.setPadding(dp(PAD_H), dp(5), dp(PAD_H), dp(5));
        collapseSub.setOrientation(LinearLayout.VERTICAL);
        collapseSub.setBackgroundColor(CARD_COLOR);
        collapseSub.setVisibility(View.GONE);
        mCollapse = collapseSub;

        final TextView textView = new TextView(getContext);
        textView.setPadding(dp(PAD_H), dp(10), dp(PAD_H), dp(10));
        textView.setText("▽ " + text + " ▽");
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(CATEGORY_COLOR);
        textView.setTypeface(null, Typeface.BOLD);
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(16));
        gd.setColor(CARD_COLOR);
        gd.setStroke(dp(1), CARD_BORDER);
        textView.setBackground(gd);

        if (expanded) {
            collapseSub.setVisibility(View.VISIBLE);
            textView.setText("△ " + text + " △");
        }

        textView.setOnClickListener(new View.OnClickListener() {
            boolean isChecked = expanded;

            @Override
            public void onClick(View v) {

                boolean z = !isChecked;
                isChecked = z;
                if (z) {
                    collapseSub.setVisibility(View.VISIBLE);
                    textView.setText("△ " + text + " △");
                    return;
                }
                collapseSub.setVisibility(View.GONE);
                textView.setText("▽ " + text + " ▽");
            }
        });
        collapse.addView(textView);
        collapse.addView(collapseSub);
        linLayout.addView(collapse);
    }

    private void Category(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(text));
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(CATEGORY_COLOR); // teks kategori #A8B0BF
        textView.setTypeface(null, Typeface.BOLD);
        textView.setPadding(dp(PAD_H), dp(8), dp(PAD_H), dp(4));
        textView.setTextSize(13.0f);
        linLayout.addView(textView);
    }

    private void TextView(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(text));
        textView.setTextColor(TEXT_DIM);
        textView.setPadding(dp(PAD_H), dp(5), dp(PAD_H), dp(5));
        linLayout.addView(textView);
    }

    private void WebTextView(LinearLayout linLayout, String text) {
        WebView wView = new WebView(getContext);
        wView.loadData(text, "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setPadding(dp(PAD_H), dp(5), dp(PAD_H), dp(5));
        wView.getSettings().setCacheMode(android.webkit.WebSettings.LOAD_NO_CACHE);
        linLayout.addView(wView);
    }

    private boolean isViewCollapsed() {
        return rootFrame == null || mCollapsed.getVisibility() == View.VISIBLE;
    }

    //For our image a little converter
    private int convertDipToPixels(int i) {
        return (int) ((((float) i) * getContext.getResources().getDisplayMetrics().density) + 0.5f);
    }

    private int dp(int i) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, (float) i, getContext.getResources().getDisplayMetrics());
    }

    // versi float untuk radius token (24f / 999f)
    private int dpf(float f) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, f, getContext.getResources().getDisplayMetrics());
    }

    public void setVisibility(int view) {
        if (rootFrame != null) {
            rootFrame.setVisibility(view);
        }
    }

    public void onDestroy() {
        if (rootFrame != null) {
            mWindowManager.removeView(rootFrame);
        }
    }
}
