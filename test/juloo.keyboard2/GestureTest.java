package juloo.keyboard2;

import org.junit.Test;
import static org.junit.Assert.*;

public class GestureTest
{
  @Test
  public void rebase_direction_after_side_key_change()
  {
    Gesture gesture = new Gesture(14);
    gesture.changed_direction(2);
    assertEquals(Gesture.Name.Circle, gesture.get_gesture());

    gesture.rebase_direction(2);

    assertEquals(2, gesture.current_direction());
    assertEquals(Gesture.Name.Swipe, gesture.get_gesture());
  }
}
