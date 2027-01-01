/*
 * Yet Another UserAgent Analyzer
 * Copyright (C) 2013-2026 Niels Basjes
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nl.basjes.parse.useragent.calculate;

import nl.basjes.parse.useragent.AgentField;
import nl.basjes.parse.useragent.UserAgent.MutableUserAgent;
import nl.basjes.parse.useragent.utils.Normalize;

import java.util.Collections;
import java.util.Set;

import static nl.basjes.parse.useragent.UserAgent.DEVICE_BRAND;
import static nl.basjes.parse.useragent.UserAgent.LAYOUT_ENGINE_NAME;
import static nl.basjes.parse.useragent.utils.Normalize.isLowerCase;

public class CalculateLayoutEngineName extends FieldCalculator {
    @Override
    public void calculate(MutableUserAgent userAgent) {
        // Cleanup the name of the layout engine
        AgentField name = userAgent.get(LAYOUT_ENGINE_NAME);
        String value = name.getValue();
        if (isLowerCase(value)) {
            userAgent.setForced(
                LAYOUT_ENGINE_NAME,
                Normalize.brand(value),
                name.getConfidence());
        }
    }

    @Override
    public String getCalculatedFieldName() {
        return LAYOUT_ENGINE_NAME;
    }

    @Override
    public Set<String> getDependencies() {
        return Collections.singleton(DEVICE_BRAND);
    }
}
