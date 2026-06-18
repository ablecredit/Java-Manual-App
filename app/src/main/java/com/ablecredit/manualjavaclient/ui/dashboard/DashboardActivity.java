package com.ablecredit.manualjavaclient.ui.dashboard;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.ui.flow.FlowFragment;
import com.ablecredit.manualjavaclient.ui.home.HomeFragment;
import com.ablecredit.manualjavaclient.ui.profile.ProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DashboardActivity extends AppCompatActivity {

    private static final String TAG_HOME = "tag_home";
    private static final String TAG_FLOW = "tag_flow";
    private static final String TAG_PROFILE = "tag_profile";

    private HomeFragment homeFragment;
    private FlowFragment flowFragment;
    private ProfileFragment profileFragment;
    private Fragment activeFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);

        if (savedInstanceState == null) {
            homeFragment = new HomeFragment();
            flowFragment = new FlowFragment();
            profileFragment = new ProfileFragment();

            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragment_container, profileFragment, TAG_PROFILE).hide(profileFragment)
                    .add(R.id.fragment_container, flowFragment, TAG_FLOW).hide(flowFragment)
                    .add(R.id.fragment_container, homeFragment, TAG_HOME)
                    .commit();
            activeFragment = homeFragment;
        } else {
            FragmentManager fm = getSupportFragmentManager();
            homeFragment = (HomeFragment) fm.findFragmentByTag(TAG_HOME);
            if (homeFragment == null) homeFragment = new HomeFragment();
            flowFragment = (FlowFragment) fm.findFragmentByTag(TAG_FLOW);
            if (flowFragment == null) flowFragment = new FlowFragment();
            profileFragment = (ProfileFragment) fm.findFragmentByTag(TAG_PROFILE);
            if (profileFragment == null) profileFragment = new ProfileFragment();

            activeFragment = null;
            for (Fragment f : fm.getFragments()) {
                if (!f.isHidden()) { activeFragment = f; }
            }
            if (activeFragment == null) activeFragment = homeFragment;
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) { switchTo(homeFragment); return true; }
            if (id == R.id.nav_flow) { switchTo(flowFragment); return true; }
            if (id == R.id.nav_profile) { switchTo(profileFragment); return true; }
            return false;
        });
    }

    private void switchTo(Fragment fragment) {
        if (activeFragment == null || activeFragment == fragment) return;
        getSupportFragmentManager().beginTransaction()
                .hide(activeFragment)
                .show(fragment)
                .commit();
        activeFragment = fragment;
    }
}
