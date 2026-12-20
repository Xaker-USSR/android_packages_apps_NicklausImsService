package org.nicklaus.ims;

import android.telephony.ims.ImsService;
import android.telephony.ims.feature.ImsFeature;
import android.telephony.ims.feature.MmTelFeature;
import android.telephony.ims.stub.ImsConfigImplBase;
import android.telephony.ims.stub.ImsFeatureConfiguration;
import android.telephony.ims.stub.ImsRegistrationImplBase;
import android.util.Log;

/**
 * Minimal A11 IMS service for bring-up. Purpose: check whether signalling a
 * registered IMS stack makes the framework/rild bring up the IMS PDN and
 * attach, before porting the full A7 MTK IMS Java stack.
 */
public class NicklausImsService extends ImsService {
    private static final String TAG = "NicklausIms";
    private final ImsRegistrationImplBase mRegistration = new ImsRegistrationImplBase();

    /**
     * The base ImsService implementation returns an EMPTY feature configuration. ImsResolver
     * treats this app as a carrier service (carrier config overrides ims_mmtel_package), so the
     * manifest MMTEL_FEATURE metadata is ignored and the dynamic query is the only way for the
     * framework to learn that we support MMTEL. Without this override createMmTelFeature() is
     * never called and MmTelFeatureConnection reports "create: binder is null!".
     */
    @Override
    public ImsFeatureConfiguration querySupportedImsFeatures() {
        Log.i(TAG, "querySupportedImsFeatures: advertising MMTEL for slots 0 and 1");
        return new ImsFeatureConfiguration.Builder()
                .addFeature(0, ImsFeature.FEATURE_MMTEL)
                .addFeature(1, ImsFeature.FEATURE_MMTEL)
                .build();
    }

    /** Base impl returns null -> framework gets "Fail to get ImsConfigImpl" and
     *  repeatedly calls turnOffIms while carrier config churns. */
    @Override
    public ImsConfigImplBase getConfig(int slotId) {
        Log.i(TAG, "getConfig slot=" + slotId);
        return new ImsConfigImplBase();
    }

    @Override
    public ImsRegistrationImplBase getRegistration(int slotId) {
        Log.i(TAG, "getRegistration slot=" + slotId);
        return mRegistration;
    }

    @Override
    public MmTelFeature createMmTelFeature(int slotId) {
        Log.i(TAG, "createMmTelFeature slot=" + slotId);
        MmTelFeature feature = new MmTelFeature() {
            @Override
            public void onFeatureReady() {
                Log.i(TAG, "onFeatureReady slot=" + slotId);
                setFeatureState(ImsFeature.STATE_READY);
                MmTelFeature.MmTelCapabilities caps = new MmTelFeature.MmTelCapabilities();
                caps.addCapabilities(MmTelFeature.MmTelCapabilities.CAPABILITY_TYPE_VOICE);
                caps.addCapabilities(MmTelFeature.MmTelCapabilities.CAPABILITY_TYPE_SMS);
                notifyCapabilitiesStatusChanged(caps);
                mRegistration.onRegistered(ImsRegistrationImplBase.REGISTRATION_TECH_LTE);
                Log.i(TAG, "signalled IMS registered (LTE), slot=" + slotId);
            }
        };
        feature.setFeatureState(ImsFeature.STATE_READY);
        return feature;
    }
}
