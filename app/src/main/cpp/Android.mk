LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := freeformnative
LOCAL_SRC_FILES := freeformnative.cpp VerifiedRendererHook.cpp GpuDepthCapture.cpp AsyncMaskReadback.cpp
LOCAL_CPPFLAGS := -std=c++17 -fvisibility=hidden
# https://developer.android.com/guide/practices/page-sizes#compile-r27-lower
LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
LOCAL_LDLIBS := -llog -landroid -lEGL -lGLESv3 -ldl
include $(BUILD_SHARED_LIBRARY)
