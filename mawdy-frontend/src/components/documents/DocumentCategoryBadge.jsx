import React from 'react';

import { DOCUMENT_CATEGORY_CONFIG } from '../../utils/constants';

export const DocumentCategoryBadge = ({ category }) => {
  const cat = DOCUMENT_CATEGORY_CONFIG[category];

  const label = cat?.label || category || 'DOCUMENT';

  const badgeClass =
      category === 'FACTURE'
          ? 'badge-doc-facture'
          : category === 'JUSTIFICATIF'
              ? 'badge-doc-justificatif'
              : category === 'SIGNATURE'
                  ? 'badge-doc-signature'
                  : 'badge-neutral';

  return (
      <span className={`badge ${badgeClass}`}>
      {label}
    </span>
  );
};

export default DocumentCategoryBadge;