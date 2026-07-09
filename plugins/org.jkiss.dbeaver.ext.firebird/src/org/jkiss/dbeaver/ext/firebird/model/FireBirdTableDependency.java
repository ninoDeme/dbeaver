/*
 * DBeaver - Universal Database Manager
 * Copyright (C) 2010-2026 DBeaver Corp and others
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jkiss.dbeaver.ext.firebird.model;

import org.jkiss.code.NotNull;
import org.jkiss.code.Nullable;
import org.jkiss.dbeaver.DBException;
import org.jkiss.dbeaver.ext.generic.model.GenericTableBase;
import org.jkiss.dbeaver.model.DBPDataSource;
import org.jkiss.dbeaver.model.meta.Property;
import org.jkiss.dbeaver.model.runtime.DBRProgressMonitor;
import org.jkiss.dbeaver.model.struct.DBSObject;

public class FireBirdTableDependency implements DBSObject {

    private final DBSObject parent;
    private final String dependentName;
    private final int dependentType;
    private final String relationName;
    private final String fieldName;

    public FireBirdTableDependency(
        @NotNull DBSObject parent,
        @NotNull String dependentName,
        int dependentType,
        @Nullable String relationName,
        @Nullable String fieldName
    ) {
        this.parent = parent;
        this.dependentName = dependentName.trim();
        this.dependentType = dependentType;
        this.relationName = relationName != null ? relationName.trim() : null;
        this.fieldName = fieldName != null ? fieldName.trim() : null;
    }

    @NotNull
    @Override
    public String getName() {
        return dependentName;
    }

    @Nullable
    @Override
    public String getDescription() {
        return null;
    }

    @Override
    public DBSObject getParentObject() {
        return parent;
    }

    @Override
    public DBPDataSource getDataSource() {
        return parent.getDataSource();
    }

    @Override
    public boolean isPersisted() {
        return true;
    }

    private GenericTableBase getOurTable() {
        if (parent instanceof FireBirdTableColumn) {
            return ((FireBirdTableColumn) parent).getTable();
        } else if (parent instanceof GenericTableBase) {
            return (GenericTableBase) parent;
        }
        return null;
    }

    private org.jkiss.dbeaver.ext.generic.model.GenericStructContainer getContainer() {
        if (parent instanceof FireBirdTableColumn) {
            return ((FireBirdTableColumn) parent).getTable().getContainer();
        } else if (parent instanceof GenericTableBase) {
            return ((GenericTableBase) parent).getContainer();
        }
        return null;
    }

    @Nullable
    @Property(viewable = true, order = 0, name = "Source Column")
    public Object getSourceColumn(DBRProgressMonitor monitor) throws DBException {
        if (parent instanceof FireBirdTableColumn) {
            return parent;
        }
        if (fieldName == null) {
            return null;
        }
        if (parent instanceof GenericTableBase) {
            return ((GenericTableBase) parent).getAttribute(monitor, fieldName);
        }
        return fieldName;
    }

    @Nullable
    @Property(viewable = true, order = 1, name = "Dependent")
    public Object getDependentObject(DBRProgressMonitor monitor) throws DBException {
        org.jkiss.dbeaver.ext.generic.model.GenericStructContainer container = getContainer();
        DBSObject dependent = null;
        if (container != null) {
            switch (dependentType) {
                case 0: // Table
                case 1: // View
                case 3: // Computed column
                    dependent = container.getTable(monitor, dependentName);
                    break;
                case 2: // Trigger
                    if (relationName != null) {
                        for (org.jkiss.dbeaver.ext.generic.model.GenericTrigger<?> trigger : container.getTableTriggers(monitor)) {
                            if (trigger.getName().equalsIgnoreCase(dependentName)) {
                                dependent = trigger;
                                break;
                            }
                        }
                    } else {
                        for (org.jkiss.dbeaver.ext.generic.model.GenericTrigger<?> trigger : container.getTriggers(monitor)) {
                            if (trigger.getName().equalsIgnoreCase(dependentName)) {
                                dependent = trigger;
                                break;
                            }
                        }
                    }
                    break;
                case 5: // Procedure
                case 15: // Stored function
                    dependent = container.getProcedure(monitor, dependentName);
                    break;
                case 9: // Column
                    if (relationName != null) {
                        org.jkiss.dbeaver.ext.generic.model.GenericTableBase table = container.getTable(monitor, relationName);
                        if (table != null && fieldName != null) {
                            dependent = table.getAttribute(monitor, fieldName);
                        }
                    }
                    break;
            }
        }
        return dependent != null ? dependent : dependentName;
    }

    @Nullable
    @Property(viewable = true, order = 2)
    public String getDependentType() {
        switch (dependentType) {
            case 0: return "Table";
            case 1: return "View";
            case 2: return "Trigger";
            case 3: return "Computed column";
            case 4: return "CHECK constraint";
            case 5: return "Procedure";
            case 6: return "Index expression";
            case 7: return "Exception";
            case 8: return "User";
            case 9: return "Column";
            case 10: return "Index";
            case 15: return "Stored function";
            case 18: return "Package header";
            case 19: return "Package body";
            default: return "Unknown (" + dependentType + ")";
        }
    }

    @Nullable
    @Property(viewable = true, order = 3, name = "Relation")
    public Object getRelationTable(DBRProgressMonitor monitor) throws DBException {
        if (relationName == null) {
            return null;
        }
        GenericTableBase ourTable = getOurTable();
        if (ourTable != null && relationName.equalsIgnoreCase(ourTable.getName())) {
            return null;
        }
        org.jkiss.dbeaver.ext.generic.model.GenericStructContainer container = getContainer();
        DBSObject relation = null;
        if (container != null) {
            relation = container.getTable(monitor, relationName);
        }
        return relation != null ? relation : relationName;
    }

    @Nullable
    @Property(viewable = true, order = 4, name = "Column")
    public Object getColumnObject(DBRProgressMonitor monitor) throws DBException {
        if (relationName == null || fieldName == null) {
            return null;
        }
        GenericTableBase ourTable = getOurTable();
        if (ourTable != null && relationName.equalsIgnoreCase(ourTable.getName())) {
            return null;
        }
        org.jkiss.dbeaver.ext.generic.model.GenericStructContainer container = getContainer();
        DBSObject columnObj = null;
        if (container != null) {
            org.jkiss.dbeaver.ext.generic.model.GenericTableBase table = container.getTable(monitor, relationName);
            if (table != null) {
                columnObj = table.getAttribute(monitor, fieldName);
            }
        }
        return columnObj != null ? columnObj : fieldName;
    }
}
