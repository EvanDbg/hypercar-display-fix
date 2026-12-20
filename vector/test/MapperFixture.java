/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
// Modified: extracted Android 17 allocation functions; JVM fakes for services and non-desktop mode.
package cc.evan.hclab;
import java.util.*;
import static cc.evan.hclab.MapperFixture.Allocator.calculateGroupId;
class MapperFixture {
 static final String GROUP_TYPE_PRIMARY="", GROUP_TYPE_SECONDARY="secondary_mode",TAG="test";
 static final int REASON_NON_DESKTOP=0,REASON_PROJECTED=1,REASON_EXTENDED=2,REASON_FALLBACK=3;
 static class TextUtils {static boolean isEmpty(String s){return s==null||s.isEmpty();}}
 static class Slog {static void i(String t,String s){}}
 static class Display {static final int INVALID_DISPLAY_GROUP=-1,DEFAULT_DISPLAY_GROUP=0,TYPE_INTERNAL=1,TYPE_EXTERNAL=2;}
 static class Info {int type=5,flags=0x984,displayId=400,logicalWidth=320,logicalHeight=180,ownerUid=0;
  String ownerPackageName="com.android.shell",name="hc-isolation-probe-17",uniqueId="virtual:com.android.shell,0,hc-isolation-probe-17,7";}
 static class DisplayDeviceInfo {static final int FLAG_OWN_DISPLAY_GROUP=1;int type=5,flags=1;}
 static class DisplayDevice {String getUniqueId(){return "fixture";} DisplayDeviceInfo getDisplayDeviceInfoLocked(){return new DisplayDeviceInfo();}}
 static class LogicalDisplay {
  private int mDisplayId=400,mDisplayGroupId=-1;private String mDisplayGroupName;private Info mBaseDisplayInfo=new Info();
  boolean isValidLocked(){return true;} DisplayDevice getPrimaryDisplayDeviceLocked(){return new DisplayDevice();}
  int getDisplayIdLocked(){return mDisplayId;} String getLayoutGroupNameLocked(){return mDisplayGroupName;}
  void updateDisplayGroupIdLocked(int id){mDisplayGroupId=id;}
 }
 static class DisplayGroup {static final int FLAG_DEFAULT_GROUP_ADJACENT=1;int id,flags;String name;Set<LogicalDisplay> members=new HashSet<>();
  DisplayGroup(int i){id=i;} void setGroupName(String s){name=s;} String getGroupName(){return name;} int getGroupId(){return id;}
  void setFlags(int f){flags=f;} int getFlags(){return flags;} void addDisplayLocked(LogicalDisplay d){members.add(d);} void removeDisplayLocked(LogicalDisplay d){members.remove(d);}}
 static class SparseArray<T> extends LinkedHashMap<Integer,T>{int keyAt(int i){return new ArrayList<>(keySet()).get(i);} public T valueAt(int i){return get(keyAt(i));}void append(int id,T t){put(id,t);}int indexOfKey(int id){return new ArrayList<>(keySet()).indexOf(id);}}
 static class Allocator {int mReason; int getContentModeForDisplayLocked(LogicalDisplay d,int type){return REASON_NON_DESKTOP;}
    public String decideRequiredGroupTypeLocked(LogicalDisplay display, int type) {
        mReason = getContentModeForDisplayLocked(display, type);
        return switch (mReason) {
            case REASON_NON_DESKTOP, REASON_EXTENDED, REASON_FALLBACK -> GROUP_TYPE_PRIMARY;
            case REASON_PROJECTED -> GROUP_TYPE_SECONDARY;
            default -> GROUP_TYPE_PRIMARY;
        };
    }
    public static int calculateGroupId(String requiredGroupType,
            SparseArray<DisplayGroup> displayGroups) {
        // go through display groups, find one group with the correct tag.
        final int size = displayGroups.size();
        int calculatedGroup = Display.INVALID_DISPLAY_GROUP;
        for (int i = 0; i < size; i++) {
            final DisplayGroup displayGroup = displayGroups.valueAt(i);
            if (displayGroup.getGroupName().equals(requiredGroupType)) {
                calculatedGroup = displayGroups.keyAt(i);
                break;
            }
        }
        return calculatedGroup;
    }
    public int getReason() {
        return mReason;
    }
 }
 static class Flags {boolean isSeparateTimeoutsEnabled(){return true;}}
 final Flags mFlags=new Flags();final Allocator mDisplayGroupAllocator=new Allocator();
 final Map<String,Integer> mVirtualDeviceDisplayMapping=new HashMap<>(),mDisplayGroupIdsByName=new HashMap<>();
 final SparseArray<Integer> mDeviceDisplayGroupIds=new SparseArray<>(); final SparseArray<DisplayGroup> mDisplayGroups=new SparseArray<>();int mNextNonDefaultGroupId=1;
 MapperFixture(){DisplayGroup zero=new DisplayGroup(0);zero.name="";mDisplayGroups.put(0,zero);}
 int getDisplayGroupIdFromDisplayIdLocked(int id){for(DisplayGroup g:mDisplayGroups.values())for(LogicalDisplay d:g.members)if(d.mDisplayId==id)return g.id;return -1;}
 DisplayGroup getDisplayGroupLocked(int id){return mDisplayGroups.get(id);}
 void assign(LogicalDisplay d){assignDisplayGroupLocked(d);}
    private void assignDisplayGroupLocked(LogicalDisplay display) {
        if (!display.isValidLocked()) { // null check for display.mPrimaryDisplayDevice
            return;
        }
        // updated primary device directly from LogicalDisplay (not from DisplayInfo)
        final DisplayDevice displayDevice = display.getPrimaryDisplayDeviceLocked();
        // final in LogicalDisplay
        final int displayId = display.getDisplayIdLocked();
        final String primaryDisplayUniqueId = displayDevice.getUniqueId();
        final Integer linkedDeviceUniqueId =
                mVirtualDeviceDisplayMapping.get(primaryDisplayUniqueId);

        // Get current display group data
        int groupId = getDisplayGroupIdFromDisplayIdLocked(displayId);
        Integer deviceDisplayGroupId = null;
        if (linkedDeviceUniqueId != null
                && mDeviceDisplayGroupIds.indexOfKey(linkedDeviceUniqueId) > 0) {
            deviceDisplayGroupId = mDeviceDisplayGroupIds.get(linkedDeviceUniqueId);
        }
        final DisplayGroup oldGroup = getDisplayGroupLocked(groupId);

        // groupName directly from LogicalDisplay (not from DisplayInfo)
        String groupName = display.getLayoutGroupNameLocked();
        // DisplayDeviceInfo is safe to use, it is updated earlier
        final DisplayDeviceInfo displayDeviceInfo = displayDevice.getDisplayDeviceInfoLocked();

        int decidedGroupId = Display.INVALID_DISPLAY_GROUP;

        // Choose a display group based on the content mode type of the display.
        String requiredGroupType = GROUP_TYPE_PRIMARY;

        if (mFlags.isSeparateTimeoutsEnabled() && TextUtils.isEmpty(groupName)) {
            requiredGroupType = mDisplayGroupAllocator.decideRequiredGroupTypeLocked(
                    display, displayDeviceInfo.type);
            decidedGroupId = calculateGroupId(requiredGroupType, mDisplayGroups);
            groupName = requiredGroupType;
        }
        // Get the new display group if a change is needed, if display group name is empty and
        // {@code DisplayDeviceInfo.FLAG_OWN_DISPLAY_GROUP} is not set, and required group type
        // has not been decided, the display is assigned to the default display group.
        final boolean needsOwnDisplayGroup =
                (displayDeviceInfo.flags & DisplayDeviceInfo.FLAG_OWN_DISPLAY_GROUP) != 0
                        || !TextUtils.isEmpty(groupName);
        final boolean hasOwnDisplayGroup = groupId != Display.DEFAULT_DISPLAY_GROUP;
        final boolean needsDeviceDisplayGroup =
                !needsOwnDisplayGroup && linkedDeviceUniqueId != null;
        final boolean hasDeviceDisplayGroup =
                deviceDisplayGroupId != null && groupId == deviceDisplayGroupId;
        if (groupId == Display.INVALID_DISPLAY_GROUP
                || hasOwnDisplayGroup != needsOwnDisplayGroup
                || hasDeviceDisplayGroup != needsDeviceDisplayGroup
                || decidedGroupId != Display.INVALID_DISPLAY_GROUP) {
            groupId =
                    assignDisplayGroupIdLocked(needsDeviceDisplayGroup, needsOwnDisplayGroup,
                            display.getLayoutGroupNameLocked(), needsDeviceDisplayGroup,
                            linkedDeviceUniqueId, decidedGroupId);
        }

        // Create a new group if needed
        DisplayGroup newGroup = getDisplayGroupLocked(groupId);
        if (newGroup == null) {
            newGroup = new DisplayGroup(groupId);
            newGroup.setGroupName(groupName);
            mDisplayGroups.append(groupId, newGroup);

            int reason = mDisplayGroupAllocator.getContentModeForDisplayLocked(
                    display, displayDeviceInfo.type);

            // We set the flag only if the group being created is a non-default group, is internal
            // or external(We don't want to set FLAG_DEFAULT_GROUP_ADJACENT for virtual displays)
            // and is in projected,extended or non desktop mode
            if (groupId != Display.DEFAULT_DISPLAY_GROUP
                    && (displayDeviceInfo.type == Display.TYPE_INTERNAL
                            || displayDeviceInfo.type == Display.TYPE_EXTERNAL)
                    && (reason == REASON_PROJECTED || reason == REASON_EXTENDED)) {
                newGroup.setFlags(DisplayGroup.FLAG_DEFAULT_GROUP_ADJACENT);
            }
        }
        if (oldGroup != newGroup) {
            if (oldGroup != null) {
                oldGroup.removeDisplayLocked(display);
            }
            newGroup.addDisplayLocked(display);
            display.updateDisplayGroupIdLocked(groupId);
            Slog.i(TAG, "Setting new display group " + groupId + " for display "
                    + displayId + ", from previous group: "
                    + (oldGroup != null ? oldGroup.getGroupId() : "null")
                    + ", for reason: " + mDisplayGroupAllocator.getReason()
                    + ", with flags: " + newGroup.getFlags());
        }
    }
    private int assignDisplayGroupIdLocked(boolean needsDeviceDisplayGroup,
            boolean isOwnDisplayGroup, String displayGroupName,
            boolean isDeviceDisplayGroup, Integer linkedDeviceUniqueId, int decidedGroupId) {
        if (decidedGroupId != Display.INVALID_DISPLAY_GROUP && !needsDeviceDisplayGroup) {
            return decidedGroupId;
        }
        if (isDeviceDisplayGroup && linkedDeviceUniqueId != null) {
            int deviceDisplayGroupId = mDeviceDisplayGroupIds.get(linkedDeviceUniqueId);
            // A value of 0 indicates that no device display group was found.
            if (deviceDisplayGroupId == 0) {
                deviceDisplayGroupId = mNextNonDefaultGroupId++;
                mDeviceDisplayGroupIds.put(linkedDeviceUniqueId, deviceDisplayGroupId);
            }
            return deviceDisplayGroupId;
        }
        if (!isOwnDisplayGroup) return Display.DEFAULT_DISPLAY_GROUP;
        Integer displayGroupId = mDisplayGroupIdsByName.get(displayGroupName);
        if (displayGroupId == null) {
            displayGroupId = Integer.valueOf(mNextNonDefaultGroupId++);
            mDisplayGroupIdsByName.put(displayGroupName, displayGroupId);
        }
        return displayGroupId;
    }
 static int group(LogicalDisplay d){return d.mDisplayGroupId;}static Info info(LogicalDisplay d){return d.mBaseDisplayInfo;}
 static void named(LogicalDisplay d,String s){d.mDisplayGroupName=s;} static void id(LogicalDisplay d,int i){d.mDisplayId=d.mBaseDisplayInfo.displayId=i;}
}
