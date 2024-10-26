import java.io.FileDescriptor;
import java.security.Permission;

public class DefaultSecurityManager extends SecurityManager{
    @Override
    public void checkPermission(Permission perm) {
        super.checkPermission(perm);
    }

    @Override
    public void checkRead(FileDescriptor fd) {
        throw new RuntimeException("禁止读取！！！");
    }


}