package com.unilms.backend.typehandler;

import com.unilms.backend.model.UserAccount.Role;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

@MappedTypes(Role.class)
@MappedJdbcTypes(JdbcType.VARCHAR)
public class RoleTypeHandler extends BaseTypeHandler<Role> {

    @Override
    public void setNonNullParameter(
        PreparedStatement ps,
        int i,
        Role parameter,
        JdbcType jdbcType
    ) throws SQLException {
        ps.setString(i, parameter.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public Role getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return fromDb(rs.getString(columnName));
    }

    @Override
    public Role getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return fromDb(rs.getString(columnIndex));
    }

    @Override
    public Role getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return fromDb(cs.getString(columnIndex));
    }

    private Role fromDb(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Role.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown global_role value: " + value, ex);
        }
    }
}
