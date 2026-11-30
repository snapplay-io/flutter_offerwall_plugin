package io.snapplay.s2offerwall_flutter;

import androidx.annotation.NonNull;
import android.app.Activity;
import android.util.Log;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.Map;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.embedding.engine.plugins.activity.ActivityAware;
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding;

import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;
import io.flutter.plugin.common.PluginRegistry;
import io.flutter.embedding.engine.plugins.FlutterPlugin;

import s2.adapi.sdk.offerwall.S2Offerwall;
import s2.adapi.sdk.offerwall.S2RewardedAdRequest;

public class S2OfferwallFlutterPlugin implements FlutterPlugin, MethodChannel.MethodCallHandler, EventChannel.StreamHandler, ActivityAware {
    private MethodChannel methodChannel;
    private EventChannel eventChannel;
    private EventChannel.EventSink eventSink;

    private Activity activity;

    @Override
    public void onAttachedToEngine(@NonNull FlutterPluginBinding flutterPluginBinding) {
        methodChannel = new MethodChannel(flutterPluginBinding.getBinaryMessenger(), "s2offerwall_flutter");
        methodChannel.setMethodCallHandler(this);

        eventChannel = new EventChannel(flutterPluginBinding.getBinaryMessenger(), "s2offerwall_flutter/events");
        eventChannel.setStreamHandler(this);

        // 여기서 registerOfferwallListener() 를 호출하면 안된다.
        //
        // S2Offerwall 의 EventListener / RewardedAdListener 는 static 인데,
        // 앱에 FlutterEngine 이 두 개 이상 생기면 (FCM 백그라운드 핸들러,
        // flutter_local_notifications 예약 알림, workmanager 등)
        // GeneratedPluginRegistrant 가 엔진마다 플러그인을 새로 등록한다.
        // 그러면 나중에 붙은 인스턴스가 static 리스너를 가져가는데,
        // 그 인스턴스에는 Dart 구독이 없어 eventSink 가 영구 null 이 되고
        // 모든 이벤트가 즉시 no-ad 로 응답되어 앱 RV 가 조용히 동작하지 않는다.
        //
        // 그래서 Dart 가 실제로 이벤트를 구독한 인스턴스(onListen)에서만 등록한다.
    }

    @Override
    public void onDetachedFromEngine(@NonNull FlutterPluginBinding binding) {
        methodChannel.setMethodCallHandler(null);
        eventChannel.setStreamHandler(null);
    }

    @Override
    public void onAttachedToActivity(@NonNull ActivityPluginBinding binding) {
        this.activity = binding.getActivity();
    }

    @Override
    public void onDetachedFromActivityForConfigChanges() {
        activity = null;
    }

    @Override
    public void onReattachedToActivityForConfigChanges(@NonNull ActivityPluginBinding binding) {
        activity = binding.getActivity();
    }

    @Override
    public void onDetachedFromActivity() {
        activity = null;
    }

    @Override
    public void onListen(Object arguments, EventChannel.EventSink events) {
        Log.e("S2OfferwallPlugin", "EventChannel onListen called " + arguments);
        this.eventSink = events;

        // Dart 구독이 확보된 이 인스턴스가 SDK 리스너를 가져간다.
        // 여러 FlutterEngine 이 있어도 Dart 가 붙어있는 인스턴스만 여기에 들어온다.
        registerOfferwallListener();
    }

    @Override
    public void onCancel(Object arguments) {
        Log.e("S2OfferwallPlugin", "EventChannel onCancel called " + arguments);
        this.eventSink = null;
    }

    @Override
    public void onMethodCall(@NonNull MethodCall call, @NonNull MethodChannel.Result result) {
        if (activity == null) {
            Log.e("S2OfferwallPlugin", "Activity is null when " + call.method + " called!");
            result.error("NO_ACTIVITY", "Activity is not attached", null);
            return;
        }

        if ("initSdk".equals(call.method)) {
            S2Offerwall.initSdk(activity, new S2Offerwall.InitializeListener() {
                @Override
                public void onSuccess() {
                    activity.runOnUiThread(() -> {
                        if (eventSink != null) {
                            Map<String, Object> event = new HashMap<>();
                            event.put("event", "onInitCompleted");
                            event.put("flag", true);
                            eventSink.success(event);
                        }
                    });
                }

                @Override
                public void onFailure() {
                    activity.runOnUiThread(() -> {
                        if (eventSink != null) {
                            Map<String, Object> event = new HashMap<>();
                            event.put("event", "onInitCompleted");
                            event.put("flag", false);
                            eventSink.success(event);
                        }
                    });
                }
            });

            result.success(null);
        }
        else if ("showOfferwall".equals(call.method)) {
            String placementName = call.argument("placementName");
            S2Offerwall.startActivity(activity, placementName);
            result.success(null); 
        }
        else if ("setAppId".equals(call.method)) {
            String appId = call.argument("appId");
            S2Offerwall.setAppId(activity, appId);
            result.success(null);
        }
        else if ("setAppIdForAndroid".equals(call.method)) {
            String appId = call.argument("appId");
            S2Offerwall.setAppId(activity, appId);
            result.success(null);
        }
        else if ("setAppIdForIOS".equals(call.method)) {
            //Log.d("S2OfferwallPlugin", "setAppIdForIOS called on Android platform : no action taken.");
            result.success(null);
        }
        else if ("setUserName".equals(call.method)) {
            String userName = call.argument("userName");
            String displayName = call.argument("displayName");
            Log.d("S2OfferwallPlugin", "setUserName called with userName: " + userName + ", displayName: " + displayName);
            S2Offerwall.setUserName(activity, userName, displayName);
            result.success(null);
        }
        else if ("getUserName".equals(call.method)) {
            String userName = S2Offerwall.getUserName(activity);
            result.success(userName);
        }
        else if ("resetUserName".equals(call.method)) {
            S2Offerwall.resetUserName(activity);
            result.success(null);
        }
        else if ("presentATTPopup".equals(call.method)) {
            result.success(null);
        }
        else if ("setConsentDialogRequired".equals(call.method)) {
            Boolean required = call.argument("required");
            S2Offerwall.setConsentDialogRequired(activity, required != null ? required : false);
            result.success(null);
        }
        else if ("setConsentAgreed".equals(call.method)) {
            Boolean agreed = call.argument("agreed");
            S2Offerwall.setConsentAgreed(activity, agreed != null ? agreed : false);
            result.success(null);
        }
        else if ("requestMaxPointData".equals(call.method)) {
            new Thread(() -> {
                String data = S2Offerwall.requestMaxPointData(activity);
                result.success(data);
            }).start();
        }
        else if ("requestOfferwallData".equals(call.method)) {
            final String placementName = call.argument("placementName");
            final Boolean isEmbeded = call.argument("isEmbeded");

            new Thread(() -> {
                String data = S2Offerwall.requestOfferwallData(activity, placementName, isEmbeded);
                result.success(data);
            }).start();
        }
        else if ("openAdItem".equals(call.method)) {
            Number advId = call.argument("advId");
            boolean needDetail = call.argument("needDetail");
            String placementFrom = call.argument("placementFrom");

            S2Offerwall.openAdItem(activity, advId.longValue(), needDetail, placementFrom);
            result.success(null);
        }
        else if ("openHelpdesk".equals(call.method)) {
            // 고객센터 화면. 결과 코드(0 / 10112 로그인 필요 / 10901 미초기화)를 그대로 Dart 로 돌려준다.
            String tab = call.argument("tab");
            result.success(S2Offerwall.openHelpdesk(activity, tab));
        }
        else if ("setEventAdFreeUntil".equals(call.method)) {
            // 이벤트 RV 광고 제거권 만료시각 (epoch millis). Dart int 는 크기에 따라 Integer/Long 으로 오므로 Number 로 받는다.
            Number untilMillis = call.argument("untilMillis");
            S2Offerwall.setEventAdFreeUntil(activity, untilMillis != null ? untilMillis.longValue() : 0L);
            result.success(null);
        }
        else if ("getEventAdFreeUntil".equals(call.method)) {
            result.success(S2Offerwall.getEventAdFreeUntil(activity));
        }
        else if ("closeTop".equals(call.method)) {
            S2Offerwall.closeTop();
            result.success(null);
        }
        else if ("closeAll".equals(call.method)) {
            S2Offerwall.closeAll();
            result.success(null);
        }
        else if ("reportRewardedAdResult".equals(call.method)) {
            // 앱 RV 결과. Dart 는 네이티브 request 객체를 들 수 없으므로 requestId 로 결과를 알린다.
            String requestId = call.argument("requestId");
            String rvResult = call.argument("result");

            S2Offerwall.reportRewardedAdResult(requestId, rvResult);
            result.success(null);
        }
        else if ("getPlatformVersion".equals(call.method)) {
            result.success("Android " + android.os.Build.VERSION.RELEASE);
        }
        else {
            result.notImplemented();
        }
    }

    // 앱 RV 요청을 Dart 로 전달한다.
    // Dart 는 네이티브 request 객체를 가질 수 없으므로 requestId 문자열만 넘기고,
    // 결과는 reportRewardedAdResult 메서드 호출로 되돌려 받는다.
    private void sendRewardedAdEvent(String eventName, S2RewardedAdRequest request) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (eventSink == null) {
                // Dart 쪽 이벤트 스트림이 아직 연결되지 않았다.
                // 이벤트 페이지가 타임아웃까지 기다리지 않도록 즉시 응답한다.
                Log.e("S2OfferwallPlugin", "no event sink. reply to rewarded-ad request. " + eventName);
                if ("onRewardedAdShow".equals(eventName)) {
                    request.onDismissed();
                }
                else {
                    request.onNoAd();
                }
                return;
            }

            Map<String, Object> event = new HashMap<>();
            event.put("event", eventName);
            event.put("requestId", request.getRequestId());
            event.put("slot", request.getSlot());
            eventSink.success(event);
        });
    }

    private void registerRewardedAdListener() {
        S2Offerwall.setRewardedAdListener(new S2Offerwall.RewardedAdListener() {
            @Override
            public void onRewardedAdRequested(S2RewardedAdRequest request) {
                sendRewardedAdEvent("onRewardedAdRequested", request);
            }

            @Override
            public void onRewardedAdShow(S2RewardedAdRequest request) {
                sendRewardedAdEvent("onRewardedAdShow", request);
            }
        });
    }

    private void registerOfferwallListener() {
        registerRewardedAdListener();

        S2Offerwall.setEventListener(new S2Offerwall.EventListener() {
            @Override
            public void onLoginRequested(String param) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (eventSink != null) {
                        Map<String, Object> event = new HashMap<>();
                        event.put("event", "onLoginRequested");
                        event.put("param", param);
                        eventSink.success(event);
                    }
                });
            }

            @Override
            public void onCloseRequested(String param) {
                
            }

            @Override
            public void onPermissionRequested(String permission) {
                
            }
        });
    }
}