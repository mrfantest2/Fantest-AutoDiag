LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := restore
LOCAL_SRC_FILES := restore.c
LOCAL_CFLAGS := -O2 -Wall
include $(BUILD_SHARED_LIBRARY)
