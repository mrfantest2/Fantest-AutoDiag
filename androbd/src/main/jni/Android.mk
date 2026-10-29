LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := restore
LOCAL_SRC_FILES := restore.c
LOCAL_CFLAGS := -O2 -Wall
# NDK r27 needs both flags for 16 KB LOAD and RELRO alignment.
LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
include $(BUILD_SHARED_LIBRARY)
