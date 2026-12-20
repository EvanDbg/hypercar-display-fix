/*
 * Copyright (C) 2012 The Android Open Source Project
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
// Modified: use Android 17 Notifier's group-to-display projection with a JVM display registry.
package cc.evan.hclab;
import java.util.HashMap;
import static cc.evan.hclab.MapperFixture.*;
class InteractivityTest {
 private final HashMap<Integer,Boolean> mDisplayInteractivities=new HashMap<>();
 private final MapperFixture f=new MapperFixture();
 private final class Displays {
  int[] getDisplayIdsForGroup(int id){return f.getDisplayGroupLocked(id).members.stream().mapToInt(LogicalDisplay::getDisplayIdLocked).toArray();}
 }
 private final Displays mDisplayManagerInternal=new Displays();
    private void updateDisplayInteractivities(int groupId, boolean interactive) {
        final int[] displayIds = mDisplayManagerInternal.getDisplayIdsForGroup(groupId);
        for (int displayId : displayIds) {
            mDisplayInteractivities.put(displayId, interactive);
        }

    }
 static void verify(boolean ok){if(!ok)throw new AssertionError("group projection failed");}
 void test()throws Throwable{
  LogicalDisplay physical=new LogicalDisplay(),probe=new LogicalDisplay(),unrelated=new LogicalDisplay();
  id(physical,0);info(physical).type=1;info(physical).name="physical";f.getDisplayGroupLocked(0).addDisplayLocked(physical);
  id(unrelated,602);info(unrelated).name="other";f.assign(unrelated);
  Gate gate=new Gate(LogicalDisplay.class);gate.around(probe,()->{f.assign(probe);return null;});
  int n=group(probe);verify(n>0);
  // Input assumptions, NOT power outcomes. No code here invokes Android power APIs.
  updateDisplayInteractivities(n,true);updateDisplayInteractivities(0,false);
  verify(Boolean.FALSE.equals(mDisplayInteractivities.get(0)));verify(Boolean.FALSE.equals(mDisplayInteractivities.get(602)));
  verify(Boolean.TRUE.equals(mDisplayInteractivities.get(400)));
  System.out.println("JVM model: IF display group 0 asleep + probe group awake => "+mDisplayInteractivities);
  updateDisplayInteractivities(n,false);verify(Boolean.FALSE.equals(mDisplayInteractivities.get(400)));
  updateDisplayInteractivities(0,true);verify(Boolean.FALSE.equals(mDisplayInteractivities.get(400)));
  verify(Boolean.TRUE.equals(mDisplayInteractivities.get(602)));verify(Boolean.TRUE.equals(mDisplayInteractivities.get(0)));
  System.out.println("PASS: independent group transition model; no real touch or power assertions");
 }
 public static void main(String[] args)throws Throwable{new InteractivityTest().test();}
}
